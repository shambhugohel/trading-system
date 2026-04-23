package com.fixengine.pipeline;

import com.fixengine.dedup.DeduplicationService;
import com.fixengine.error.ErrorHandler;
import com.fixengine.event.DomainEvent;
import com.fixengine.event.OrderReceived;
import com.fixengine.mapper.Mapper;
import com.fixengine.model.Order;
import com.fixengine.model.RawMessage;
import com.fixengine.parser.ParseException;
import com.fixengine.parser.Parser;
import com.fixengine.repository.OrderRepository;
import com.fixengine.session.Session;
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
    @Mock private ErrorHandler errorHandler;
    @Mock private Session session;

    private FixMessageHandler handler;

    @BeforeEach
    void setUp() {
        handler = new FixMessageHandler(
            parser, protocolValidation, businessValidation, dedup, mapper, repository, eventPublisher, errorHandler, session, null, null, null
        );
    }

    @Test
    void shouldProcessValidFixMessageSuccessfully() throws Exception {
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|";
        RawMessage rawMessage = new RawMessage(rawFix, "123", "D", 1);
        DomainEvent event = new OrderReceived(new Order("123", "AAPL", 0.0, 100, '1'));

        when(parser.parse(rawFix)).thenReturn(rawMessage);
        doNothing().when(protocolValidation).validate(rawMessage);
        doNothing().when(businessValidation).validate(rawMessage);
        when(dedup.handleDuplicate(rawMessage, session)).thenReturn(false);
        when(mapper.map(rawMessage)).thenReturn(event);

        handler.handle(rawFix);

        verify(repository).save(event);
        verify(eventPublisher).publish(event);
        verifyNoInteractions(errorHandler);
    }

    @Test
    void shouldStopProcessingIfDuplicateMessage() throws Exception {
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|";
        RawMessage rawMessage = new RawMessage(rawFix, "123", "D", 1);

        when(parser.parse(rawFix)).thenReturn(rawMessage);
        doNothing().when(protocolValidation).validate(rawMessage);
        doNothing().when(businessValidation).validate(rawMessage);
        when(dedup.handleDuplicate(rawMessage, session)).thenReturn(true);

        handler.handle(rawFix);

        verifyNoInteractions(mapper, repository, eventPublisher, errorHandler);
    }

    @Test
    void shouldHandleParseException() throws Exception {
        String rawFix = "invalid";
        ParseException parseException = new ParseException("Invalid message");
        when(parser.parse(rawFix)).thenThrow(parseException);

        handler.handle(rawFix);

        verify(errorHandler).handleParseError(parseException);
        verifyNoInteractions(protocolValidation, businessValidation, dedup, mapper, repository, eventPublisher);
    }

    @Test
    void shouldHandleProtocolValidationException() throws Exception {
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|";
        RawMessage rawMessage = new RawMessage(rawFix, "123", "D", 1);
        ProtocolValidationException validationException = new ProtocolValidationException("Missing field", "D", 55);

        when(parser.parse(rawFix)).thenReturn(rawMessage);
        doThrow(validationException).when(protocolValidation).validate(rawMessage);

        handler.handle(rawFix);

        verify(errorHandler).handleProtocolError(validationException);
        verifyNoInteractions(businessValidation, dedup, mapper, repository, eventPublisher);
    }
}
