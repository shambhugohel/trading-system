package com.fixengine.error;

import com.fixengine.parser.ParseException;
import com.fixengine.validation.BusinessValidationException;
import com.fixengine.validation.ProtocolValidationException;

public interface ErrorHandler {
    void handleParseError(ParseException e);
    void handleProtocolError(ProtocolValidationException e);
    void handleBusinessError(BusinessValidationException e);
    void handleSystemError(Exception e);
}
