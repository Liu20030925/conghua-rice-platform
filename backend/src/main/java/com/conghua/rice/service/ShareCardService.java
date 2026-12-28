package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.dto.Citation;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.entity.ShareCard;
import com.conghua.rice.entity.User;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.mapper.QaRecordMapper;
import com.conghua.rice.mapper.ShareCardMapper;
import com.conghua.rice.mapper.UserMapper;
import com.conghua.rice.security.UserContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.InputStream;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShareCardService {

    private static final String DISCLAIMER = "内容由 AI 依据知识库生成，仅供科普参考，请以官方公开资料为准";

    /** 分享令牌用密码学安全随机数生成，避免可预测/熵不足导致链接被枚举 */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ShareCardMapper shareCardMapper;
    private final ArticleMapper articleMapper;
    private final QaRecordMapper qaRecordMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    @Value("${app.share-card-dir}")
    private String shareCardDir;

    public Map<String, Object> create(int cardType, long sourceId) {
        ShareCard card = new ShareCard();
        card.setCardType(cardType);
        card.setSourceId(sourceId);
        card.setAiLabel(1);
        card.setDisclaimer(DISCLAIMER);
        card.setCreateUserId(UserContext.getUserId());
        card.setExpireStatus(0);
        card.setShareToken(newShareToken());

        if (cardType == 1) {
            Article a = articleMapper.selectById(sourceId);
            if (a == null) {
                throw new BusinessException("文章不存在");
            }
            card.setTitle(a.getTitle());
            card.setSummary(a.getSummary());
            User author = userMapper.selectById(a.getAuthorId());
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("type", "article");
            meta.put("title", a.getTitle());
            meta.put("author", author == null ? "" : (author.getNickname() != null ? author.getNickname() : author.getUsername()));
            meta.put("publishTime", a.getCreateTime() == null ? null : a.getCreateTime().toString());
            meta.put("sourceNote", "科普文章");
            card.setSourceMeta(writeJson(meta));
        } else if (cardType == 2) {
            QaRecord q = qaRecordMapper.selectById(sourceId);
            if (q == null) {
                throw new BusinessException("问答记录不存在");
            }
            // 越权防护：问答记录是私有数据，只允许分享自己的。
            // sourceId 是自增主键、可被枚举，缺此校验等于开放他人问答导出。
            if (!Objects.equals(q.getUserId(), UserContext.getUserId())) {
                throw new BusinessException(403, "只能分享自己的问答记录");
            }
            card.setTitle(q.getQuestion());
            card.setSummary(q.getAnswer() != null && q.getAnswer().length() > 100
                    ? q.getAnswer().substring(0, 100) : q.getAnswer());
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("type", "qa");
            meta.put("question", q.getQuestion());
            meta.put("citations", parseCitations(q.getCitations()));
            meta.put("retrievalTime", q.getCreateTime() == null ? null : q.getCreateTime().toString());
            card.setSourceMeta(writeJson(meta));
        } else {
            throw new BusinessException("非法的卡片类型");
        }

        shareCardMapper.insert(card);
        return publicView(card);
    }

    public Map<String, Object> getByToken(String token) {
        ShareCard card = shareCardMapper.selectOne(new LambdaQueryWrapper<ShareCard>()
                .eq(ShareCard::getShareToken, token));
        if (card == null) {
            throw new BusinessException(404, "分享卡片不存在");
        }
        return publicView(card);
    }

    public void saveImage(Long userId, String token, MultipartFile file) {
        ShareCard card = shareCardMapper.selectOne(new LambdaQueryWrapper<ShareCard>()
                .eq(ShareCard::getShareToken, token));
        if (card == null) {
            throw new BusinessException(404, "分享卡片不存在");
        }
        // 归属校验：分享链接是公开的，不能让任意登录用户覆盖他人的分享图
        if (card.getCreateUserId() != null && !card.getCreateUserId().equals(userId)) {
            throw new BusinessException(403, "只能修改自己创建的分享卡片");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("图片不能为空");
        }
        // 分享图会落到对外的 /uploads 目录，必须自己校验大小与内容：
        // 只接受 PNG（前端 html2canvas 输出），拒绝把 HTML/脚本伪装成图片写入公开目录
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new BusinessException(400, "图片不能超过 5MB");
        }
        byte[] head = new byte[8];
        try (InputStream in = file.getInputStream()) {
            if (in.read(head) < 8) {
                throw new BusinessException(400, "图片内容不合法");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(400, "图片读取失败");
        }
        boolean isPng = (head[0] & 0xFF) == 0x89 && head[1] == 0x50 && head[2] == 0x4E && head[3] == 0x47;
        if (!isPng) {
            throw new BusinessException(400, "分享图片仅支持 PNG 格式");
        }
        // 必须用绝对路径：Spring 的 transferTo 对相对路径会写到容器临时目录，导致文件"保存成功但找不到"
        File dir = new File(shareCardDir).getAbsoluteFile();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BusinessException(500, "分享图片目录创建失败");
        }
        String name = UUID.randomUUID().toString().replace("-", "") + ".png";
        try {
            file.transferTo(new File(dir, name).getAbsoluteFile());
        } catch (Exception e) {
            log.error("分享图片保存失败：{}", e.getMessage());
            throw new BusinessException("图片保存失败");
        }
        card.setImagePath("share/" + name);
        shareCardMapper.updateById(card);
    }

    public String getImagePath(String token) {
        ShareCard card = shareCardMapper.selectOne(new LambdaQueryWrapper<ShareCard>()
                .eq(ShareCard::getShareToken, token));
        return card == null ? null : card.getImagePath();
    }

    public Page<ShareCard> pageAdmin(long pageNum, long pageSize, Integer cardType) {
        return shareCardMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<ShareCard>()
                        .eq(cardType != null, ShareCard::getCardType, cardType)
                        .orderByDesc(ShareCard::getCreateTime));
    }

    private Map<String, Object> publicView(ShareCard card) {
        Map<String, Object> map = new HashMap<>();
        map.put("shareToken", card.getShareToken());
        map.put("title", card.getTitle());
        map.put("summary", card.getSummary());
        map.put("sourceMeta", parseJson(card.getSourceMeta()));
        map.put("aiLabel", card.getAiLabel());
        map.put("disclaimer", card.getDisclaimer());
        map.put("expireStatus", card.getExpireStatus());
        // 有分享图时给出可直接渲染的地址，访客打开链接即可看到卡片图片
        if (card.getImagePath() != null && !card.getImagePath().isBlank()) {
            map.put("imageUrl", "/api/share/card/" + card.getShareToken() + "/image");
        }
        map.put("createTime", card.getCreateTime() == null ? null : card.getCreateTime().toString());
        return map;
    }

    private List<Citation> parseCitations(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Citation>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    /** 32 字节随机数的 hex 表示（64 字符，匹配 share_token VARCHAR(64)） */
    private String newShareToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private Object parseJson(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return Map.of();
        }
    }
}
