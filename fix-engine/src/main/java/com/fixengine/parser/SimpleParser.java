package com.fixengine.parser;

import com.fixengine.model.RawMessage;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SimpleParser implements Parser {

    @Override
    public RawMessage parse(String rawFix) throws ParseException {
        // Handle both standard SOH and readable pipe separators
        String delimiter = rawFix.contains("\u0001") ? "\u0001" : "\\|";
        
        String msgType = extractTag(rawFix, "35", delimiter);
        String clOrdId = extractTag(rawFix, "11", delimiter);
        String seqStr = extractTag(rawFix, "34", delimiter);
        String sessionId = extractTag(rawFix, "SessionID", delimiter); // Custom injected tag
        
        if (msgType == null) {
            throw new ParseException("Missing MsgType (35)");
        }

        int seqNum = seqStr != null ? Integer.parseInt(seqStr) : 0;
        
        RawMessage msg = new RawMessage(rawFix, clOrdId, msgType, seqNum, sessionId);
        return msg;
    }

    public static String extractTag(String rawFix, String tag, String delimiter) {
        Pattern pattern = Pattern.compile("\\b" + tag + "=([^" + delimiter.replace("\\", "") + "]+)" + delimiter);
        Matcher matcher = pattern.matcher(rawFix);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}
