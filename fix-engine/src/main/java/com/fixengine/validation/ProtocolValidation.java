package com.fixengine.validation;

import com.fixengine.model.RawMessage;

public interface ProtocolValidation {
    void validate(RawMessage raw) throws ProtocolValidationException;
}
