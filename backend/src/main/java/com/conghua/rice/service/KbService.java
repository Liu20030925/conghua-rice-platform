package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.client.EmbeddingClient;
import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.client.VectorItem;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.entity.KbChunk;
import com.conghua.rice.entity.KbDocument;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.KbDocumentMapper;
import com.conghua.rice.security.UserContext;
import com.conghua.rice.util.DocumentTextExtractor;
import com.conghua.rice.util.TextChunker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class KbService {

    private static final Set<String> ALLOWED = Set.of("txt", "md", "pdf", "docx");

    /** 批量向量化单批条数 */
    private static final int EMBED_BATCH = 10;

    private final KbDocumentMapper kbDocumentMapper;
    private final KbChunkMapper kbChunkMapper;
    private final EmbeddingClient embeddingClient;
    private final RetrievalServiceClient retrievalServiceClient;
    private final StringRedisTemplate redisTemplate;

    @Value("${app.upload-dir}")
    private String uploadDir;

    public void upload(MultipartFile file, String title, String sourceUnit, String sourceUrl) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文档");
        }
        String original = file.getOriginalFilename();
        String ext = original == null ? "" : original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED.contains(ext)) {
            throw new BusinessException("仅支持 txt、md、pdf、docx 格式");
        }

        KbDocument doc = new KbDocument();
        doc.setTitle(title == null || title.isBlank() ? original : title);
        doc.setSourceUnit(sourceUnit == null ? "" : sourceUnit);
        doc.setSourceUrl(sourceUrl == null ? "" : sourceUrl);
        doc.setUploaderId(UserContext.getUserId());
        doc.setChunkCount(0);
        doc.setStatus(0);
        doc.setAuditStatus(0);
        doc.setCollectDate(LocalDate.now());
        doc.setUsageScope("仅站内科普引用");
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            throw new BusinessException("文件读取失败");
        }
        if (!DocumentTextExtractor.looksLike(ext, bytes)) {
            throw new BusinessException("文件内容与扩展名不匹配，请上传真实的 " + ext + " 文件");
        }
        String filePath = saveFile(bytes, ext);
        doc.setFilePath(filePath);
        kbDocumentMapper.insert(doc);

        try {
            String text = DocumentTextExtractor.extract(ext, bytes);
            List<String> chunks = TextChunker.chunk(text, 400, 120);
            if (chunks.isEmpty()) {
                throw new BusinessException("文档内容为空或无法解析");
            }

            List<KbChunk> saved = new ArrayList<>();
            int index = 0;
            for (String content : chunks) {
                KbChunk chunk = new KbChunk();
                chunk.setDocumentId(doc.getId());
                chunk.setChunkIndex(index++);
                chunk.setContent(content);
                chunk.setCharCount(content.length());
                chunk.setIsValid(1);
                kbChunkMapper.insert(chunk);
                saved.add(chunk);
            }

            retrievalServiceClient.add(embedChunks(saved));

            doc.setChunkCount(chunks.size());
            doc.setStatus(1);
            kbDocumentMapper.updateById(doc);
            bumpKbVersion();
        } catch (Exception e) {
            log.error("文档处理失败", e);
            doc.setStatus(3);
            kbDocumentMapper.updateById(doc);
            // 先取有效切片 ID 再置失效，否则向量库里会残留这批已入库的脏向量
            List<Long> failedIds = validChunkIds(doc.getId());
            invalidateChunks(doc.getId());
            removeVectorsSafely(failedIds);
            try {
                Files.deleteIfExists(new File(uploadDir, doc.getFilePath()).toPath());
            } catch (Exception ignored) {
            }
            throw new BusinessException("文档处理失败：" + e.getMessage());
        }
    }

    /**
     * 纯文本入库（用户投稿审核通过时调用）：切片 → 向量化 → 建文档记录。
     * 任一步失败都会清理已产生的切片/向量/文档行并抛出异常，调用方事务随之回滚。
     *
     * @return 新建的 kb_document id
     */
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public Long ingestText(String title, Long uploaderId, String content) {
        List<String> chunks = TextChunker.chunk(content, 400, 120);
        if (chunks.isEmpty()) {
            throw new BusinessException("正文内容过短或无法解析，无法加入知识库");
        }
        KbDocument doc = new KbDocument();
        doc.setTitle(title);
        doc.setSourceUnit("用户投稿");
        doc.setSourceUrl("");
        doc.setUploaderId(uploaderId);
        doc.setChunkCount(0);
        doc.setStatus(0);
        doc.setAuditStatus(1);
        doc.setCollectDate(LocalDate.now());
        doc.setUsageScope("仅站内科普引用");
        kbDocumentMapper.insert(doc);
        try {
            List<KbChunk> saved = new ArrayList<>();
            int index = 0;
            for (String c : chunks) {
                KbChunk chunk = new KbChunk();
                chunk.setDocumentId(doc.getId());
                chunk.setChunkIndex(index++);
                chunk.setContent(c);
                chunk.setCharCount(c.length());
                chunk.setIsValid(1);
                kbChunkMapper.insert(chunk);
                saved.add(chunk);
            }
            retrievalServiceClient.add(embedChunks(saved));
            doc.setChunkCount(chunks.size());
            doc.setStatus(1);
            kbDocumentMapper.updateById(doc);
            bumpKbVersion();
            return doc.getId();
        } catch (Exception e) {
            log.error("投稿文本入库失败，开始清理", e);
            List<Long> failedIds = validChunkIds(doc.getId());
            invalidateChunks(doc.getId());
            removeVectorsSafely(failedIds);
            kbDocumentMapper.deleteById(doc.getId());
            throw new BusinessException("加入知识库失败：" + e.getMessage());
        }
    }

    public Page<KbDocument> pageAdmin(long pageNum, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<KbDocument> wrapper = new LambdaQueryWrapper<KbDocument>()
                .eq(status != null, KbDocument::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), KbDocument::getTitle, keyword)
                .orderByDesc(KbDocument::getCreateTime);
        return kbDocumentMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    public void deleteDocument(Long id) {
        KbDocument doc = kbDocumentMapper.selectById(id);
        if (doc == null) {
            throw new BusinessException("文档不存在");
        }
        doc.setStatus(2);
        kbDocumentMapper.updateById(doc);
        List<Long> chunkIds = validChunkIds(id);
        invalidateChunks(id);
        removeVectorsSafely(chunkIds);
        bumpKbVersion();
    }

    public void rebuildDocument(Long id) {
        KbDocument doc = kbDocumentMapper.selectById(id);
        if (doc == null) {
            throw new BusinessException("文档不存在");
        }
        List<KbChunk> chunks = kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                .eq(KbChunk::getDocumentId, id)
                .eq(KbChunk::getIsValid, 1));
        List<Long> ids = chunks.stream().map(KbChunk::getId).toList();
        try {
            if (!ids.isEmpty()) {
                retrievalServiceClient.remove(ids);
            }
            List<VectorItem> items = embedChunks(chunks);
            if (!items.isEmpty()) {
                retrievalServiceClient.add(items);
            }
            doc.setStatus(1);
            kbDocumentMapper.updateById(doc);
            bumpKbVersion();
        } catch (Exception e) {
            log.error("重建索引失败", e);
            throw new BusinessException("重建索引失败：" + e.getMessage());
        }
    }

    /** 恢复上架/重试处理：把该文档所有切片（含已失效的）重新启用并向量化入库 */
    public void restoreDocument(Long id) {
        KbDocument doc = kbDocumentMapper.selectById(id);
        if (doc == null) {
            throw new BusinessException("文档不存在");
        }
        List<KbChunk> chunks = kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                .eq(KbChunk::getDocumentId, id)
                .orderByAsc(KbChunk::getChunkIndex));
        if (chunks.isEmpty()) {
            throw new BusinessException("该文档没有可用的切片内容，请重新上传原文档");
        }
        try {
            retrievalServiceClient.remove(chunks.stream().map(KbChunk::getId).toList());
            // 单条批量 UPDATE 替代逐切片 updateById
            kbChunkMapper.update(null, new LambdaUpdateWrapper<KbChunk>()
                    .eq(KbChunk::getDocumentId, id).set(KbChunk::getIsValid, 1));
            chunks.forEach(c -> c.setIsValid(1));
            retrievalServiceClient.add(embedChunks(chunks));
            doc.setChunkCount(chunks.size());
            doc.setStatus(1);
            kbDocumentMapper.updateById(doc);
            bumpKbVersion();
        } catch (Exception e) {
            log.error("恢复文档失败", e);
            doc.setStatus(3);
            kbDocumentMapper.updateById(doc);
            throw new BusinessException("恢复失败：" + e.getMessage());
        }
    }

    /** 查看文档切片内容 */
    public List<KbChunk> chunksOf(Long id) {
        return kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                .eq(KbChunk::getDocumentId, id)
                .orderByAsc(KbChunk::getChunkIndex));
    }

    private List<Long> validChunkIds(Long documentId) {
        return kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                        .select(KbChunk::getId)
                        .eq(KbChunk::getDocumentId, documentId)
                        .eq(KbChunk::getIsValid, 1))
                .stream().map(KbChunk::getId).toList();
    }

    private void invalidateChunks(Long documentId) {
        // 单条批量 UPDATE 替代先全查再逐行 updateById
        kbChunkMapper.update(null, new LambdaUpdateWrapper<KbChunk>()
                .eq(KbChunk::getDocumentId, documentId).set(KbChunk::getIsValid, 0));
    }

    /**
     * 批量向量化切片：每批 {@value #EMBED_BATCH} 条走一次外部接口。
     * 逐条调用时，一篇 40 切片的文档要发 40 次 HTTP，上传会明显卡顿。
     */
    private List<VectorItem> embedChunks(List<KbChunk> chunks) {
        List<VectorItem> items = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i += EMBED_BATCH) {
            List<KbChunk> slice = chunks.subList(i, Math.min(i + EMBED_BATCH, chunks.size()));
            List<List<Double>> vectors = embeddingClient.embedAll(
                    slice.stream().map(KbChunk::getContent).toList());
            if (vectors == null || vectors.size() != slice.size()) {
                throw new IllegalStateException("向量化返回条数不一致");
            }
            for (int j = 0; j < slice.size(); j++) {
                items.add(new VectorItem(slice.get(j).getId(), vectors.get(j)));
            }
        }
        return items;
    }

    /**
     * 从向量库删除切片，失败则写入 Redis 补偿队列交给 {@code VectorCleanupTask} 重试。
     * 不能只打日志：下架后若向量残留，用户仍能检索到已下架内容。
     */
    private void removeVectorsSafely(List<Long> chunkIds) {
        if (chunkIds == null || chunkIds.isEmpty()) {
            return;
        }
        try {
            retrievalServiceClient.remove(chunkIds);
        } catch (Exception e) {
            log.warn("清理向量失败，{} 条已加入补偿队列：{}", chunkIds.size(), e.getMessage());
            try {
                redisTemplate.opsForSet().add(RedisKeys.KB_VECTOR_RETRY,
                        chunkIds.stream().map(String::valueOf).toArray(String[]::new));
            } catch (Exception re) {
                log.error("写入向量补偿队列失败（需人工处理 {}）：{}", chunkIds, re.getMessage());
            }
        }
    }

    private String saveFile(byte[] bytes, String ext) {
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String dir = uploadDir + File.separator + "kb" + File.separator + month;
        new File(dir).mkdirs();
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        File target = new File(dir, name);
        try {
            Files.write(target.toPath(), bytes);
        } catch (Exception e) {
            throw new BusinessException("文件保存失败");
        }
        return "kb/" + month + "/" + name;
    }

    public String currentVersion() {
        String v = redisTemplate.opsForValue().get(RedisKeys.KB_VERSION);
        return v == null ? "0" : v;
    }

    private void bumpKbVersion() {
        redisTemplate.opsForValue().increment(RedisKeys.KB_VERSION);
        // SCAN 替代 KEYS：KEYS 是 O(N) 阻塞命令，全库 key 多时会卡住宿主 Redis
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(RedisKeys.QA_CACHE + "*").count(200).build())) {
            Set<String> keys = new HashSet<>();
            cursor.forEachRemaining(keys::add);
            if (!keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("清理问答缓存失败：{}", e.getMessage());
        }
    }
}
