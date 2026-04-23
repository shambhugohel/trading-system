package com.fixengine.validation;

public class ProtocolValidationException extends Exception {
    private final String refMsgType;
    private final int refTagId;

    public ProtocolValidationException(String message, String refMsgType, int refTagId) {
        super(message);
        this.refMsgType = refMsgType;
        this.refTagId = refTagId;
    }

    public String getRefMsgType() { return refMsgType; }
    public int getRefTagId() { return refTagId; }
}
