package com.fixengine.error;

import com.fixengine.parser.ParseException;
import com.fixengine.validation.ProtocolValidationException;

public interface ProtocolErrorHandler {
    void handleParseError(ParseException e);
    void handleProtocolError(ProtocolValidationException e);
}
