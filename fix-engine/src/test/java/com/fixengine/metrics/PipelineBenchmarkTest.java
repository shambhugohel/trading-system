package com.fixengine.metrics;

import com.fixengine.dedup.DeduplicationService;
import com.fixengine.error.ErrorHandler;
import com.fixengine.event.DomainEvent;
import com.fixengine.event.OrderReceived;
import com.fixengine.mapper.Mapper;
import com.fixengine.model.RawMessage;
import com.fixengine.parser.Parser;
import com.fixengine.pipeline.EventPublisher;
import com.fixengine.pipeline.FixMessageHandler;
import com.fixengine.repository.OrderRepository;
import com.fixengine.session.Session;
import com.fixengine.validation.BusinessValidation;
import com.fixengine.validation.ProtocolValidation;
import org.junit.jupiter.api.Test;

class PipelineBenchmarkTest {

    @Test
    void benchmarkPipeline() throws Exception {
        // Use manual stubs instead of Mockito to avoid OutOfMemoryError from invocation recording
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|";
        RawMessage rawMessage = new RawMessage();
        rawMessage.setMsgType("D");
        rawMessage.setClOrdId("123");
        DomainEvent event = new OrderReceived();

        Parser parser = raw -> rawMessage;
        ProtocolValidation pValidation = raw -> {};
        BusinessValidation bValidation = raw -> {};
        DeduplicationService dedup = new DeduplicationService() {
            @Override public boolean handleDuplicate(RawMessage raw, Session s) { return false; }
        };
        Mapper mapper = raw -> event;
        OrderRepository repository = e -> {};
        EventPublisher eventPublisher = e -> {};
        ErrorHandler errorHandler = new ErrorHandler() {
            @Override public void handleParseError(com.fixengine.parser.ParseException e) {}
            @Override public void handleProtocolError(com.fixengine.validation.ProtocolValidationException e) {}
            @Override public void handleBusinessError(com.fixengine.validation.BusinessValidationException e) {}
            @Override public void handleSystemError(Exception e) {}
        };
        Session session = new Session() {
            @Override public void send(com.fixengine.model.ExecutionReport r) {}
            @Override public void send(com.fixengine.model.Reject r) {}
        };

        LatencyTracker parseTracker = new LatencyTracker();
        LatencyTracker valTracker = new LatencyTracker();
        LatencyTracker e2eTracker = new LatencyTracker();

        FixMessageHandler handler = new FixMessageHandler(
                parser, pValidation, bValidation, dedup, mapper, repository, eventPublisher, errorHandler, session, parseTracker, valTracker, e2eTracker
        );

        // Warmup (JVM JIT compilation)
        for (int i = 0; i < 100_000; i++) {
            handler.handle(rawFix);
        }

        // Reset tracker for actual measurement
        parseTracker = new LatencyTracker();
        valTracker = new LatencyTracker();
        e2eTracker = new LatencyTracker();
        handler = new FixMessageHandler(
                parser, pValidation, bValidation, dedup, mapper, repository, eventPublisher, errorHandler, session, parseTracker, valTracker, e2eTracker
        );

        // Actual Run
        int iterations = 1_000_000;
        for (int i = 0; i < iterations; i++) {
            handler.handle(rawFix);
        }

        e2eTracker.printReport("FixMessageHandler End-to-End Pipeline Benchmark");
    }
}
