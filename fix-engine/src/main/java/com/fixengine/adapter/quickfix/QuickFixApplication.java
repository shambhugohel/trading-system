package com.fixengine.adapter.quickfix;

import com.fixengine.queue.InboundQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;

public class QuickFixApplication implements Application {
    private static final Logger logger = LoggerFactory.getLogger(QuickFixApplication.class);
    private final InboundQueue queue;

    public QuickFixApplication(InboundQueue queue) {
        this.queue = queue;
    }

    @Override
    public void onCreate(SessionID sessionId) {
        logger.info("SESSION CREATED: {}", sessionId);
    }

    @Override
    public void onLogon(SessionID sessionId) {
        logger.info("SESSION LOGON: {}", sessionId);
    }

    @Override
    public void onLogout(SessionID sessionId) {
        logger.info("SESSION LOGOUT: {}", sessionId);
    }

    @Override
    public void toAdmin(Message message, SessionID sessionId) {
        // Logging outbound admin
    }

    @Override
    public void fromAdmin(Message message, SessionID sessionId) throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, RejectLogon {
        logger.info("INBOUND ADMIN FIX: {}", message.toString());
        // E.g., ResendRequest intercepts could happen here if necessary.
        // But for now, we just pass Logon, Heartbeat, TestRequest, etc to the domain 
        // to respond symmetrically or process them.
        try {
            String rawFix = message.toString();
            // We can inject the session ID into the string or let the parser handle it.
            // For now, let's just queue the raw string and let the pipeline extract standard tags
            // OR inject it: 
            rawFix += "SessionID=" + sessionId.toString() + "|"; 
            queue.offer(rawFix);
        } catch (Exception e) {
            logger.error("Failed to queue admin message", e);
        }
    }

    @Override
    public void toApp(Message message, SessionID sessionId) throws DoNotSend {
        // Logging outbound app
    }

    @Override
    public void fromApp(Message message, SessionID sessionId) throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, UnsupportedMessageType {
        logger.info("INBOUND APP FIX: {}", message.toString());
        try {
            String rawFix = message.toString();
            // Append internal SessionID routing flag
            rawFix += "SessionID=" + sessionId.toString() + "|"; 
            queue.offer(rawFix);
        } catch (Exception e) {
            logger.error("Failed to queue app message", e);
        }
    }
}
