package com.btl.ltnc.common.exception;

import java.io.IOException;

/** Server tu choi yeu cau. */
public class RequestFailedException extends IOException {
    public RequestFailedException(String message) {
        super(message);
    }
}
