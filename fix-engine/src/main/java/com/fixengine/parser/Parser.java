package com.fixengine.parser;

import com.fixengine.model.RawMessage;

public interface Parser {
    RawMessage parse(String rawFix) throws ParseException;
}
