// Backend source file for GlobalExceptionHandler.
package org.example.bookmanage.exception;

import jakarta.validation.ConstraintViolationException;
import org.example.bookmanage.common.Result;
import org.example.bookmanage.common.ResultCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    

    @ExceptionHandler(ServiceException.class)
    public Result<?> handleServiceException(ServiceException e) {
        log.error(e.getMessage() != null ? e.getMessage() : "业务异常", e);
        return Result.error(e.getCode(), e.getMessage());
    }

    

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        log.error("参数校验失败", e);
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(org.springframework.validation.FieldError::getDefaultMessage)
                .collect(java.util.stream.Collectors.joining("; "));
        return Result.error(ResultCode.VALIDATE_FAILED.getCode(), message);
    }

    

    @ExceptionHandler(ConstraintViolationException.class)
    public Result<?> handleConstraintViolationException(ConstraintViolationException e) {
        log.error(e.getMessage() != null ? e.getMessage() : "约束违反异常", e);
        return Result.error(ResultCode.VALIDATE_FAILED.getCode(), e.getMessage());
    }

    

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<?> handleTypeMismatchException(MethodArgumentTypeMismatchException e) {
        return Result.error(ResultCode.VALIDATE_FAILED.getCode(), "参数类型错误");
    }

    

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNoResourceFound(NoResourceFoundException e) {
        String path = e.getResourcePath();
        if (path != null && path.endsWith("favicon.ico")) {
            return ResponseEntity.notFound().build();
        }
        log.warn("静态资源未找到: {}", path);
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error(e.getMessage() != null ? e.getMessage() : "系统异常", e);
        return Result.error(ResultCode.SYSTEM_ERROR.getCode(), "系统错误");
    }
} 