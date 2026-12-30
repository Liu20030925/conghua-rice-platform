package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.dto.CommentVO;
import com.conghua.rice.entity.Comment;
import com.conghua.rice.entity.User;
import com.conghua.rice.mapper.CommentMapper;
import com.conghua.rice.mapper.UserMapper;
import com.conghua.rice.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;
    private final UserMapper userMapper;

    public void create(Long articleId, String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("评论内容不能为空");
        }
        if (content.length() > 500) {
            throw new BusinessException("评论不能超过 500 字");
        }
        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setUserId(UserContext.getUserId());
        comment.setContent(content);
        comment.setAuditStatus(0);
        commentMapper.insert(comment);
    }

    public List<CommentVO> listApproved(Long articleId) {
        List<Comment> comments = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getArticleId, articleId)
                .eq(Comment::getAuditStatus, 1)
                .orderByDesc(Comment::getCreateTime)
                .last("limit 500"));
        Map<Long, String> nicknames = nicknames(comments);
        return comments.stream().map(c -> CommentVO.from(c, nicknames.get(c.getUserId()))).collect(Collectors.toList());
    }

    public IPage<CommentVO> pageAdmin(long pageNum, long pageSize, Integer auditStatus) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<Comment>()
                .eq(auditStatus != null, Comment::getAuditStatus, auditStatus)
                .orderByDesc(Comment::getCreateTime);
        Page<Comment> page = commentMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        Map<Long, String> nicknames = nicknames(page.getRecords());
        return page.convert(c -> CommentVO.from(c, nicknames.get(c.getUserId())));
    }

    public void audit(Long id, Integer auditStatus) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException("评论不存在");
        }
        comment.setAuditStatus(auditStatus);
        comment.setAuditTime(LocalDateTime.now());
        comment.setAuditorId(UserContext.getUserId());
        commentMapper.updateById(comment);
    }

    /** 批量查昵称：一次 IN 查询替代逐条 selectById；用户已删除时昵称为 null（Collectors.toMap 对 null 值会抛 NPE） */
    private Map<Long, String> nicknames(List<Comment> comments) {
        List<Long> ids = comments.stream().map(Comment::getUserId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (User u : userMapper.selectList(new LambdaQueryWrapper<User>()
                .select(User::getId, User::getNickname, User::getUsername).in(User::getId, ids))) {
            map.put(u.getId(), u.getNickname() != null ? u.getNickname() : u.getUsername());
        }
        return map;
    }
}
