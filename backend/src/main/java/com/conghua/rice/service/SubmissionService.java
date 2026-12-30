package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.dto.SubmissionRequest;
import com.conghua.rice.dto.SubmissionVO;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.entity.User;
import com.conghua.rice.entity.UserSubmission;
import com.conghua.rice.mapper.ArticleCategoryMapper;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.mapper.UserMapper;
import com.conghua.rice.mapper.UserSubmissionMapper;
import com.conghua.rice.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户投稿：提交（敏感词初筛 + 频控在控制器层）→ 管理员审核 →
 * 通过后事务内同时发布文章（sourceType=2 用户投稿）并调用 KbService.ingestText 加入知识库；
 * 知识库入库失败会抛异常并回滚整个审核操作，管理员可稍后重试。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final UserSubmissionMapper submissionMapper;
    private final ArticleMapper articleMapper;
    private final ArticleCategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final KbService kbService;
    private final SensitiveWordService sensitiveWordService;
    private final CoverArtService coverArtService;

    /* ================= 用户端 ================= */

    @Transactional(rollbackFor = Exception.class)
    public void submit(SubmissionRequest req) {
        // 管理员账号不参与投稿（与答题同款隔离）：官方内容由文章管理直接发布
        com.conghua.rice.security.LoginUser lu = UserContext.get();
        if (lu != null && lu.getUserType() != null && lu.getUserType() == 1) {
            throw new BusinessException("管理员账号不参与投稿，官方内容请直接在文章管理中发布");
        }
        ArticleCategory cat = categoryMapper.selectById(req.getCategoryId());
        if (cat == null || cat.getStatus() == null || cat.getStatus() != 1) {
            throw new BusinessException("分类不存在或已下架，请重新选择");
        }
        // 敏感词初筛：标题、摘要、正文一起查
        String combined = req.getTitle() + "\n" + (req.getSummary() == null ? "" : req.getSummary())
                + "\n" + req.getContent();
        String hit = sensitiveWordService.hitWords(combined).stream()
                .findFirst().orElse(null);
        if (hit != null) {
            throw new BusinessException("内容包含违规词（" + hit + "），请修改后再投稿");
        }
        // 同一用户不允许重复投递同名待审稿件
        Long dup = submissionMapper.selectCount(new LambdaQueryWrapper<UserSubmission>()
                .eq(UserSubmission::getUserId, UserContext.getUserId())
                .eq(UserSubmission::getTitle, req.getTitle())
                .eq(UserSubmission::getStatus, UserSubmission.STATUS_PENDING));
        if (dup != null && dup > 0) {
            throw new BusinessException("你已有一篇同名待审稿件，请耐心等待审核");
        }

        UserSubmission s = new UserSubmission();
        s.setUserId(UserContext.getUserId());
        s.setTitle(req.getTitle().trim());
        s.setSummary(req.getSummary() == null ? null : req.getSummary().trim());
        s.setContent(req.getContent());
        s.setCategoryId(req.getCategoryId());
        s.setStatus(UserSubmission.STATUS_PENDING);
        submissionMapper.insert(s);
    }

    /** 我的投稿列表 */
    public IPage<SubmissionVO> pageMine(long pageNum, long pageSize) {
        Page<UserSubmission> page = submissionMapper.selectPage(new Page<>(pageNum, Math.min(pageSize, 50)),
                new LambdaQueryWrapper<UserSubmission>()
                        .eq(UserSubmission::getUserId, UserContext.getUserId())
                        .orderByDesc(UserSubmission::getCreateTime));
        Map<Long, String> cats = categoryNames(page.getRecords());
        return page.convert(s -> SubmissionVO.from(s, null, cats.get(s.getCategoryId()), false));
    }

    /** 撤回待审稿件 */
    public void withdraw(Long id) {
        UserSubmission s = submissionMapper.selectById(id);
        if (s == null || s.getUserId() == null || !s.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException("投稿不存在");
        }
        if (s.getStatus() == null || s.getStatus() != UserSubmission.STATUS_PENDING) {
            throw new BusinessException("只有待审核的稿件可以撤回");
        }
        s.setStatus(UserSubmission.STATUS_WITHDRAWN);
        submissionMapper.updateById(s);
    }

    /* ================= 管理端 ================= */

    public IPage<SubmissionVO> pageAdmin(long pageNum, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<UserSubmission> wrapper = new LambdaQueryWrapper<UserSubmission>()
                .eq(status != null, UserSubmission::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), UserSubmission::getTitle, keyword)
                .orderByDesc(UserSubmission::getCreateTime);
        Page<UserSubmission> page = submissionMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        Map<Long, String> usernames = usernames(page.getRecords());
        Map<Long, String> cats = categoryNames(page.getRecords());
        return page.convert(s -> SubmissionVO.from(s, usernames.get(s.getUserId()),
                cats.get(s.getCategoryId()), false));
    }

    /** 投稿详情（审核弹窗预览正文用） */
    public SubmissionVO detail(Long id) {
        UserSubmission s = submissionMapper.selectById(id);
        if (s == null) {
            throw new BusinessException("投稿不存在");
        }
        return SubmissionVO.from(s, username(s.getUserId()), categoryName(s.getCategoryId()), true);
    }

    /** 审核入口：approve=true 通过（发布文章+入库），否则驳回（需给原因） */
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, boolean approve, String reason) {
        UserSubmission s = submissionMapper.selectById(id);
        if (s == null) {
            throw new BusinessException("投稿不存在");
        }
        if (s.getStatus() == null || s.getStatus() != UserSubmission.STATUS_PENDING) {
            throw new BusinessException("该稿件已处理过，请刷新列表");
        }
        if (!approve && (reason == null || reason.isBlank())) {
            throw new BusinessException("驳回时请填写原因");
        }
        if (approve) {
            Long articleId = publishArticle(s);
            Long kbDocId = kbService.ingestText(s.getTitle(), s.getUserId(), s.getContent());
            s.setArticleId(articleId);
            s.setKbDocId(kbDocId);
        }
        s.setStatus(approve ? UserSubmission.STATUS_APPROVED : UserSubmission.STATUS_REJECTED);
        s.setRejectReason(approve ? null : reason.trim());
        s.setReviewBy(UserContext.getUserId());
        s.setReviewTime(LocalDateTime.now());
        submissionMapper.updateById(s);
        log.info("投稿审核完成: id={} result={} article={} kbDoc={} reviewer={}",
                id, approve ? "通过" : "驳回", s.getArticleId(), s.getKbDocId(), UserContext.getUserId());
    }

    /** 通过后发布为正式文章：sourceType=2 表示用户投稿；同时自动配一张智能封面（失败不阻断审核） */
    private Long publishArticle(UserSubmission s) {
        Article a = new Article();
        a.setTitle(s.getTitle());
        a.setSummary(s.getSummary());
        a.setContent(s.getContent());
        a.setCategoryId(s.getCategoryId());
        a.setAuthorId(s.getUserId());
        a.setViewCount(0);
        a.setLikeCount(0);
        a.setFavoriteCount(0);
        a.setStatus(1);
        a.setSourceType(2);
        a.setAiLabel(0);
        try {
            a.setCoverImage("/uploads/" + coverArtService.generateSmartCoverFor(s.getTitle(), s.getCategoryId()));
        } catch (Exception e) {
            log.warn("投稿封面自动生成失败，文章将无封面发布: {}", s.getTitle(), e);
        }
        articleMapper.insert(a);
        return a.getId();
    }

    /* ================= 辅助 ================= */

    private String categoryName(Long id) {
        if (id == null) return null;
        ArticleCategory c = categoryMapper.selectById(id);
        return c == null ? null : c.getName();
    }

    private String username(Long id) {
        if (id == null) return null;
        User u = userMapper.selectById(id);
        return u == null ? null : (u.getNickname() != null ? u.getNickname() : u.getUsername());
    }

    private Map<Long, String> usernames(List<UserSubmission> list) {
        List<Long> ids = list.stream().map(UserSubmission::getUserId).filter(java.util.Objects::nonNull)
                .distinct().toList();
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) return map;
        for (User u : userMapper.selectList(new LambdaQueryWrapper<User>()
                .select(User::getId, User::getNickname, User::getUsername).in(User::getId, ids))) {
            map.put(u.getId(), u.getNickname() != null ? u.getNickname() : u.getUsername());
        }
        return map;
    }

    /** 批量查分类名：一次 IN 查询替代分页逐行 selectById */
    private Map<Long, String> categoryNames(List<UserSubmission> list) {
        List<Long> ids = list.stream().map(UserSubmission::getCategoryId).filter(java.util.Objects::nonNull)
                .distinct().toList();
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) return map;
        for (ArticleCategory c : categoryMapper.selectList(new LambdaQueryWrapper<ArticleCategory>()
                .select(ArticleCategory::getId, ArticleCategory::getName).in(ArticleCategory::getId, ids))) {
            map.put(c.getId(), c.getName());
        }
        return map;
    }
}
