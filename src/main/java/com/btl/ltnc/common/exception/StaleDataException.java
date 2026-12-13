package com.btl.ltnc.common.exception;

/** Du lieu client dang sua da cu so voi server. */
public class StaleDataException extends Exception {
    public StaleDataException(String message) {
        super(message);
    }
}
