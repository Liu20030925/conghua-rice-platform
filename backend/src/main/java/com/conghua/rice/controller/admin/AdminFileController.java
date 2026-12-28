package com.conghua.rice.controller.admin;

import com.conghua.rice.common.Result;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/file")
@AdminRequired
@RequiredArgsConstructor
public class AdminFileController {

    private final FileService fileService;

    @DeleteMapping
    public Result<Void> delete(@RequestBody Map<String, String> body) {
        fileService.delete(body.get("path"));
        return Result.success();
    }
}
