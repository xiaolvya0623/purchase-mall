package com.xiaolv.xlcommon.exception;

import lombok.Data;

@Data
public class AuthException extends RuntimeException {
    private Integer code;
    private String msg;

    public AuthException(Integer code, String msg) {
        super(msg);
        this.code = code;
        this.msg = msg;
    }
}