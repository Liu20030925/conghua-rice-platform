package com.conghua.rice.service;

import com.conghua.rice.common.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileService {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "png", "webp");
    private static final Set<String> ALLOWED_TYPES = Set.of("article", "base", "kb", "share", "avatar");
    private static final long MAX_SIZE = 5 * 1024 * 1024;

    @Value("${app.upload-dir}")
    private String uploadDir;

    public String upload(MultipartFile file, String type) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (type == null || !ALLOWED_TYPES.contains(type)) {
            throw new BusinessException("非法的业务类型");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("文件大小不能超过5MB");
        }
        String original = file.getOriginalFilename();
        String ext = original == null ? "" : original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException("仅支持 jpg、png、webp 图片");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            throw new BusinessException("文件读取失败");
        }
        if (!validMagic(bytes, ext)) {
            throw new BusinessException("文件内容与扩展名不符");
        }

        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        // 关键：必须用绝对路径。MultipartFile.transferTo() 对相对路径会解析到容器临时目录，
        // 导致 mkdirs 建的目录和实际写入目录不一致而抛"文件保存失败"
        File dir = new File(new File(uploadDir).getAbsoluteFile(), type + File.separator + month);
        dir.mkdirs();
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        File target = new File(dir, name);
        try {
            file.transferTo(target.getAbsoluteFile());
        } catch (Exception e) {
            log.error("文件保存失败: {}", target.getAbsolutePath(), e);
            throw new BusinessException("文件保存失败");
        }
        return type + "/" + month + "/" + name;
    }

    public void delete(String relativePath) {
        if (relativePath == null || relativePath.contains("..") || relativePath.startsWith("/")
                || relativePath.contains("\\") || relativePath.contains(":")) {
            throw new BusinessException("非法路径");
        }
        File target = new File(new File(uploadDir).getAbsoluteFile(), relativePath);
        File root = new File(uploadDir).getAbsoluteFile();
        try {
            if (!target.getCanonicalPath().startsWith(root.getCanonicalPath())) {
                throw new BusinessException("非法路径");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("路径校验失败");
        }
        if (target.exists() && target.isFile()) {
            target.delete();
        }
    }

    private boolean validMagic(byte[] b, String ext) {
        return switch (ext) {
            case "jpg" -> b.length > 2 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8;
            case "png" -> b.length > 3 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            case "webp" -> b.length > 11 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default -> false;
        };
    }
}
