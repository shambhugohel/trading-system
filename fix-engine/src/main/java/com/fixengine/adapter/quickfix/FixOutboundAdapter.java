package com.fixengine.adapter.quickfix;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Reject;
import com.fixengine.outbound.OutboundPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.Message;
import quickfix.Session;
import quickfix.SessionID;
import quickfix.SessionNotFound;

public class FixOutboundAdapter implements OutboundPort {
    private static final Logger logger = LoggerFactory.getLogger(FixOutboundAdapter.class);
    private final FixMessageConverter converter;

    public FixOutboundAdapter(FixMessageConverter converter) {
        this.converter = converter;
    }

    @Override
    public void sendExecutionReport(ExecutionReport report) {
        try {
            Message fixMsg = converter.toQuickFix(report);
            SessionID sessionId = new SessionID(report.getSessionId());
            Session.sendToTarget(fixMsg, sessionId);
            logger.info("OUTBOUND FIX (ExecutionReport): {}", fixMsg.toString());
        } catch (SessionNotFound e) {
            logger.error("Failed to send ExecutionReport. Session not found: {}", report.getSessionId());
        }
    }

    @Override
    public void sendReject(Reject reject) {
        try {
            Message fixMsg = converter.toQuickFix(reject);
            SessionID sessionId = new SessionID(reject.getSessionId());
            Session.sendToTarget(fixMsg, sessionId);
            logger.info("OUTBOUND FIX (Reject): {}", fixMsg.toString());
        } catch (SessionNotFound e) {
            logger.error("Failed to send Reject. Session not found: {}", reject.getSessionId());
        }
    }
}
