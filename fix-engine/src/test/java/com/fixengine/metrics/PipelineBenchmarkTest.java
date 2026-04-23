package com.fixengine.metrics;

import com.fixengine.dedup.DeduplicationService;
import com.fixengine.dedup.DuplicateResult;
import com.fixengine.error.BusinessErrorHandler;
import com.fixengine.error.ProtocolErrorHandler;
import com.fixengine.error.SystemErrorHandler;
import com.fixengine.event.DomainEvent;
import com.fixengine.event.OrderReceived;
import com.fixengine.mapper.Mapper;
import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Order;
import com.fixengine.model.RawMessage;
import com.fixengine.outbound.ExecutionReportBuilder;
import com.fixengine.outbound.OutboundPort;
import com.fixengine.parser.Parser;
import com.fixengine.pipeline.EventPublisher;
import com.fixengine.pipeline.FixMessageHandler;
import com.fixengine.pipeline.ProcessingContext;
import com.fixengine.repository.OrderRepository;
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
        rawMessage.setSessionId("SESSION1");
        Order order = new Order("123", "AAPL", 0.0, 100, '1', "SESSION1");
        DomainEvent event = new OrderReceived(order);
        ExecutionReport ack = new ExecutionReport();

        Parser parser = raw -> rawMessage;
        ProtocolValidation pValidation = raw -> {};
        BusinessValidation bValidation = raw -> {};
        DeduplicationService dedup = new DeduplicationService() {
            @Override public DuplicateResult check(RawMessage raw) { return new DuplicateResult(false, null); }
            @Override public void saveResponse(String id, ExecutionReport r) {}
        };
        Mapper mapper = raw -> event;
        OrderRepository repository = o -> {};
        EventPublisher eventPublisher = e -> {};
        ProtocolErrorHandler pErrorHandler = new ProtocolErrorHandler() {
            @Override public void handleParseError(com.fixengine.parser.ParseException e) {}
            @Override public void handleProtocolError(com.fixengine.validation.ProtocolValidationException e) {}
        };
        BusinessErrorHandler bErrorHandler = e -> {};
        SystemErrorHandler sErrorHandler = e -> {};
        OutboundPort outboundPort = new OutboundPort() {
            @Override public void sendExecutionReport(ExecutionReport r) {}
            @Override public void sendReject(com.fixengine.model.Reject r) {}
        };
        ExecutionReportBuilder builder = o -> ack;

        LatencyTracker parseTracker = new LatencyTracker();
        LatencyTracker valTracker = new LatencyTracker();
        LatencyTracker e2eTracker = new LatencyTracker();

        FixMessageHandler handler = new FixMessageHandler(
                parser, pValidation, bValidation, dedup, mapper, repository, eventPublisher, 
                pErrorHandler, bErrorHandler, sErrorHandler, outboundPort, builder,
                parseTracker, valTracker, e2eTracker
        );

        // Warmup (JVM JIT compilation)
        for (int i = 0; i < 100_000; i++) {
            handler.handle(new ProcessingContext(rawFix));
        }

        // Reset tracker for actual measurement
        parseTracker = new LatencyTracker();
        valTracker = new LatencyTracker();
        e2eTracker = new LatencyTracker();
        handler = new FixMessageHandler(
                parser, pValidation, bValidation, dedup, mapper, repository, eventPublisher, 
                pErrorHandler, bErrorHandler, sErrorHandler, outboundPort, builder,
                parseTracker, valTracker, e2eTracker
        );

        // Actual Run
        int iterations = 1_000_000;
        for (int i = 0; i < iterations; i++) {
            handler.handle(new ProcessingContext(rawFix));
        }

        e2eTracker.printReport("FixMessageHandler End-to-End Pipeline Benchmark", "D");
    }
}
