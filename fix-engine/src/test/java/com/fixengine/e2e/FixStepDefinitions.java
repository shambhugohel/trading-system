package com.fixengine.e2e;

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
import com.fixengine.validation.ProtocolValidationException;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.mockito.ArgumentCaptor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class FixStepDefinitions {

    private FixMessageHandler handler;
    private Parser parser;
    private ProtocolValidation protocolValidation;
    private BusinessValidation businessValidation;
    private DeduplicationService dedup;
    private Mapper mapper;
    private EventPublisher eventPublisher;
    private ProtocolErrorHandler protocolErrorHandler;
    private OutboundPort outboundPort;
    private ExecutionReportBuilder executionReportBuilder;

    @Given("the FIX engine is initialized")
    public void theFixEngineIsInitialized() {
        parser = mock(Parser.class);
        protocolValidation = mock(ProtocolValidation.class);
        businessValidation = mock(BusinessValidation.class);
        dedup = mock(DeduplicationService.class);
        mapper = mock(Mapper.class);
        OrderRepository repository = mock(OrderRepository.class);
        eventPublisher = mock(EventPublisher.class);
        protocolErrorHandler = mock(ProtocolErrorHandler.class);
        BusinessErrorHandler businessErrorHandler = mock(BusinessErrorHandler.class);
        SystemErrorHandler systemErrorHandler = mock(SystemErrorHandler.class);
        outboundPort = mock(OutboundPort.class);
        executionReportBuilder = mock(ExecutionReportBuilder.class);

        handler = new FixMessageHandler(
            parser, protocolValidation, businessValidation, dedup, mapper, repository, eventPublisher, 
            protocolErrorHandler, businessErrorHandler, systemErrorHandler, outboundPort, executionReportBuilder, 
            null, null, null
        );
    }

    private String extractTag(String rawFix, String tag) {
        Pattern pattern = Pattern.compile("\\b" + tag + "=([^|]+)\\|");
        Matcher matcher = pattern.matcher(rawFix);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    @When("it receives the raw FIX message {string}")
    public void itReceivesTheRawFIXMessage(String rawFix) throws Exception {
        String msgType = extractTag(rawFix, "35");
        String clOrdId = extractTag(rawFix, "11");
        String symbol = extractTag(rawFix, "55");
        String qtyStr = extractTag(rawFix, "38");
        String seqStr = extractTag(rawFix, "34");
        int seqNum = seqStr != null ? Integer.parseInt(seqStr) : 0;
        String sessionId = "FIX.4.4:CLIENT->SERVER";

        RawMessage rawMessage = new RawMessage(rawFix, clOrdId, msgType, seqNum, sessionId);
        when(parser.parse(rawFix)).thenReturn(rawMessage);
        when(dedup.check(rawMessage)).thenReturn(new DuplicateResult(false, null));

        if ("D".equals(msgType)) {
            if (symbol == null || qtyStr == null) {
                // Simulate protocol validation error
                doThrow(new ProtocolValidationException("Missing mandatory fields", "D", 55)).when(protocolValidation).validate(rawMessage);
            } else {
                doNothing().when(protocolValidation).validate(rawMessage);
                doNothing().when(businessValidation).validate(rawMessage);
                int qty = Integer.parseInt(qtyStr);
                Order order = new Order(clOrdId, symbol, 0.0, qty, '1', sessionId);
                OrderReceived event = new OrderReceived(order);
                event.setEventId("123");
                when(mapper.map(rawMessage)).thenReturn(event);
                
                ExecutionReport ack = new ExecutionReport();
                when(executionReportBuilder.buildAck(order)).thenReturn(ack);
            }
        } else {
            // Non-order messages
            doNothing().when(protocolValidation).validate(rawMessage);
            if ("G".equals(msgType) || "F".equals(msgType)) {
                doNothing().when(businessValidation).validate(rawMessage);
            }
            DomainEvent genericEvent = mock(DomainEvent.class);
            when(mapper.map(rawMessage)).thenReturn(genericEvent);
        }

        handler.handle(new ProcessingContext(rawFix));
    }

    @Then("the engine should publish an OrderReceived event")
    public void theEngineShouldPublishAnOrderReceivedEvent() {
        verify(eventPublisher, times(1)).publish(any(OrderReceived.class));
    }

    @And("the event should contain an order for {string} with quantity {int}")
    public void theEventShouldContainAnOrderForWithQuantity(String symbol, int qty) {
        ArgumentCaptor<DomainEvent> captor = ArgumentCaptor.forClass(DomainEvent.class);
        verify(eventPublisher).publish(captor.capture());
        
        DomainEvent event = captor.getValue();
        assertThat(event).isInstanceOf(OrderReceived.class);
        
        Order order = ((OrderReceived) event).getOrder();
        assertThat(order.getSymbol()).isEqualTo(symbol);
        assertThat(order.getQuantity()).isEqualTo(qty);
    }

    @Then("the engine should handle a ValidationException")
    public void theEngineShouldHandleAValidationException() {
        verify(protocolErrorHandler, times(1)).handleProtocolError(any(ProtocolValidationException.class));
    }

    @And("no events should be published")
    public void noEventsShouldBePublished() {
        verifyNoInteractions(eventPublisher);
    }

    @Then("the engine should process it successfully")
    public void theEngineShouldProcessItSuccessfully() {
        verifyNoInteractions(protocolErrorHandler);
        verify(eventPublisher, times(1)).publish(any(DomainEvent.class));
    }
}
