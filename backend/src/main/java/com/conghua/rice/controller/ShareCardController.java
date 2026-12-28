package com.conghua.rice.controller;

import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.security.UserContext;
import com.conghua.rice.service.ShareCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/share/card")
@RequiredArgsConstructor
public class ShareCardController {

    private final ShareCardService shareCardService;

    @RequireLogin
    @RateLimit(limit = 20, windowSeconds = 60, message = "生成分享卡片过于频繁，请稍后再试")
    @PostMapping
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        // 显式校验参数：缺失/格式错返回 400，避免 NumberFormatException 落到 500
        Object ct = body.get("cardType");
        Object sid = body.get("sourceId");
        if (ct == null || sid == null) {
            throw new BusinessException(400, "缺少 cardType 或 sourceId 参数");
        }
        int cardType;
        long sourceId;
        try {
            cardType = Integer.parseInt(String.valueOf(ct));
            sourceId = Long.parseLong(String.valueOf(sid));
        } catch (NumberFormatException e) {
            throw new BusinessException(400, "cardType/sourceId 参数不合法");
        }
        return Result.success(shareCardService.create(cardType, sourceId));
    }

    @GetMapping("/{token}")
    public Result<Map<String, Object>> get(@PathVariable String token) {
        return Result.success(shareCardService.getByToken(token));
    }

    @GetMapping("/{token}/image")
    public ResponseEntity<Void> image(@PathVariable String token) {
        String imagePath = shareCardService.getImagePath(token);
        if (imagePath == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, "/uploads/" + imagePath)
                .build();
    }

    @RequireLogin
    @PostMapping("/{token}/image")
    public Result<Void> saveImage(@PathVariable String token, @RequestParam("file") MultipartFile file) {
        shareCardService.saveImage(UserContext.getUserId(), token, file);
        return Result.success();
    }
}
