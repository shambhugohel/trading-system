package com.fixengine.validation;

import com.fixengine.model.RawMessage;

public interface BusinessValidation {
    void validate(RawMessage raw) throws BusinessValidationException;
}
