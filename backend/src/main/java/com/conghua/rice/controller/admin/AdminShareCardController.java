package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.entity.ShareCard;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.ShareCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/share/card")
@AdminRequired
@RequiredArgsConstructor
public class AdminShareCardController {

    private final ShareCardService shareCardService;

    @GetMapping("/page")
    public Result<PageResult<ShareCard>> page(@RequestParam(defaultValue = "1") long pageNum,
                                              @RequestParam(defaultValue = "10") long pageSize,
                                              @RequestParam(required = false) Integer cardType) {
        return Result.success(PageResult.of(shareCardService.pageAdmin(pageNum, pageSize, cardType)));
    }
}
