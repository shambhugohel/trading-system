package com.fixengine.validation;

public class BusinessValidationException extends Exception {
    private final String refMsgType;

    public BusinessValidationException(String message, String refMsgType) {
        super(message);
        this.refMsgType = refMsgType;
    }

    public String getRefMsgType() { return refMsgType; }
}
