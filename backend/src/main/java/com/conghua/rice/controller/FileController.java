package com.conghua.rice.controller;

import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @RequireLogin
    @RateLimit(limit = 20, windowSeconds = 60, message = "上传过于频繁，请稍后再试")
    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(defaultValue = "article") String type) {
        String path = fileService.upload(file, type);
        return Result.success(Map.of("url", "/uploads/" + path));
    }
}
