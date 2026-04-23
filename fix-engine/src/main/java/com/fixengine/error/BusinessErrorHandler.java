package com.fixengine.error;

import com.fixengine.validation.BusinessValidationException;

public interface BusinessErrorHandler {
    void handleBusinessError(BusinessValidationException e);
}
