package com.conghua.rice.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        return Result.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("参数校验失败");
        return Result.error(400, msg);
    }

    /**
     * 参数类异常统一按客户端错误返回：以前这些都会落到 handleOther，
     * 让调用方把"参数写错"误判成"服务器崩了"。
     */
    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class
    })
    public Result<Void> handleBadRequest(Exception e) {
        log.warn("请求参数不合法：{}", e.getMessage());
        return Result.error(400, "请求参数不合法");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleUploadTooLarge(MaxUploadSizeExceededException e) {
        log.warn("上传文件超出限制：{}", e.getMessage());
        return Result.error(413, "文件超出大小限制（最大 5MB）");
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public Result<Void> handleNoResource(org.springframework.web.servlet.resource.NoResourceFoundException e) {
        // 未匹配到的 API 路径返回 404 语义，而不是 500"服务器内部错误"
        return Result.error(404, "资源不存在");
    }

    @ExceptionHandler(org.springframework.dao.DuplicateKeyException.class)
    public Result<Void> handleDuplicateKey(org.springframework.dao.DuplicateKeyException e) {
        // 唯一索引兜底的并发写冲突：属于客户端可重试状态，不该冒成 500
        log.warn("唯一键冲突：{}", e.getMessage());
        return Result.error(409, "数据已存在或被同时修改，请刷新后重试");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e) {
        // 只记异常类型与消息，避免把整段 SQL / 用户输入打进日志
        log.error("系统异常：{} - {}", e.getClass().getSimpleName(), e.getMessage());
        return Result.error(500, "服务器内部错误");
    }
}
