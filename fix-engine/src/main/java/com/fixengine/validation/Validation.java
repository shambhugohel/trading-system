package com.fixengine.validation;

import com.fixengine.model.RawMessage;

public interface Validation {
    void validate(RawMessage raw) throws ValidationException;
}
