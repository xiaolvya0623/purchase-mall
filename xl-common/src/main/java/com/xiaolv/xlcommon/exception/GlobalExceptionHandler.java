package com.xiaolv.xlcommon.exception;

import com.xiaolv.xlcommon.result.Result;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    public Result handleRuntime(RuntimeException ex) {
        return Result.fail(ex.getMessage());
    }

    @ExceptionHandler({ MethodArgumentNotValidException.class, BindException.class })
    public Result handleValidation(Exception ex) {
        String msg;
        if (ex instanceof MethodArgumentNotValidException) {
            msg = ((MethodArgumentNotValidException) ex).getBindingResult().getFieldErrors()
                    .stream().map(FieldError::getDefaultMessage).collect(Collectors.joining("; "));
        } else {
            msg = ((BindException) ex).getBindingResult().getFieldErrors()
                    .stream().map(FieldError::getDefaultMessage).collect(Collectors.joining("; "));
        }
        return Result.fail(msg);
    }

    @ExceptionHandler(Exception.class)
    public Result handleOther(Exception ex) {
        return Result.fail("服务器内部错误: " + ex.getMessage());
    }
}
