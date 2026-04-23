package com.fixengine.pipeline;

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
import com.fixengine.parser.ParseException;
import com.fixengine.parser.Parser;
import com.fixengine.repository.OrderRepository;
import com.fixengine.validation.BusinessValidation;
import com.fixengine.validation.BusinessValidationException;
import com.fixengine.validation.ProtocolValidation;
import com.fixengine.validation.ProtocolValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FixMessageHandlerTest {

    @Mock private Parser parser;
    @Mock private ProtocolValidation protocolValidation;
    @Mock private BusinessValidation businessValidation;
    @Mock private DeduplicationService dedup;
    @Mock private Mapper mapper;
    @Mock private OrderRepository repository;
    @Mock private EventPublisher eventPublisher;
    @Mock private ProtocolErrorHandler protocolErrorHandler;
    @Mock private BusinessErrorHandler businessErrorHandler;
    @Mock private SystemErrorHandler systemErrorHandler;
    @Mock private OutboundPort outboundPort;
    @Mock private ExecutionReportBuilder executionReportBuilder;

    private FixMessageHandler handler;

    @BeforeEach
    void setUp() {
        handler = new FixMessageHandler(
            parser, protocolValidation, businessValidation, dedup, mapper, repository, eventPublisher, 
            protocolErrorHandler, businessErrorHandler, systemErrorHandler, outboundPort, executionReportBuilder, 
            null, null, null
        );
    }

    @Test
    void shouldProcessValidOrderSuccessfully() throws Exception {
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|";
        ProcessingContext ctx = new ProcessingContext(rawFix);
        RawMessage rawMessage = new RawMessage(rawFix, "123", "D", 1, "SESSION1");
        Order order = new Order("123", "AAPL", 0.0, 100, '1', "SESSION1");
        DomainEvent event = new OrderReceived(order);
        ExecutionReport ack = new ExecutionReport();

        when(parser.parse(rawFix)).thenReturn(rawMessage);
        doNothing().when(protocolValidation).validate(rawMessage);
        doNothing().when(businessValidation).validate(rawMessage);
        when(dedup.check(rawMessage)).thenReturn(new DuplicateResult(false, null));
        when(mapper.map(rawMessage)).thenReturn(event);
        when(executionReportBuilder.buildAck(order)).thenReturn(ack);

        handler.handle(ctx);

        verify(repository).save(order);
        verify(outboundPort).sendExecutionReport(ack);
        verify(dedup).saveResponse("123", ack);
        verify(eventPublisher).publish(event);
        verifyNoInteractions(protocolErrorHandler, businessErrorHandler, systemErrorHandler);
    }

    @Test
    void shouldStopProcessingIfDuplicateMessageAndReplayResponse() throws Exception {
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|";
        ProcessingContext ctx = new ProcessingContext(rawFix);
        RawMessage rawMessage = new RawMessage(rawFix, "123", "D", 1, "SESSION1");
        ExecutionReport cachedAck = new ExecutionReport();

        when(parser.parse(rawFix)).thenReturn(rawMessage);
        doNothing().when(protocolValidation).validate(rawMessage);
        doNothing().when(businessValidation).validate(rawMessage);
        when(dedup.check(rawMessage)).thenReturn(new DuplicateResult(true, cachedAck));

        handler.handle(ctx);

        verify(outboundPort).sendExecutionReport(cachedAck);
        verifyNoInteractions(mapper, repository, eventPublisher, protocolErrorHandler);
    }

    @Test
    void shouldHandleParseException() throws Exception {
        String rawFix = "invalid";
        ProcessingContext ctx = new ProcessingContext(rawFix);
        ParseException parseException = new ParseException("Invalid message");
        when(parser.parse(rawFix)).thenThrow(parseException);

        handler.handle(ctx);

        verify(protocolErrorHandler).handleParseError(parseException);
        verifyNoInteractions(protocolValidation, businessValidation, dedup, mapper, repository, eventPublisher);
    }

    @Test
    void shouldHandleProtocolValidationException() throws Exception {
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|";
        ProcessingContext ctx = new ProcessingContext(rawFix);
        RawMessage rawMessage = new RawMessage(rawFix, "123", "D", 1, "SESSION1");
        ProtocolValidationException validationException = new ProtocolValidationException("Missing field", "D", 55);

        when(parser.parse(rawFix)).thenReturn(rawMessage);
        doThrow(validationException).when(protocolValidation).validate(rawMessage);

        handler.handle(ctx);

        verify(protocolErrorHandler).handleProtocolError(validationException);
        verifyNoInteractions(businessValidation, dedup, mapper, repository, eventPublisher);
    }
}
