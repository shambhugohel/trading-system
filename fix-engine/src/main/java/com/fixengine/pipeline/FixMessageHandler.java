package com.fixengine.pipeline;

import com.fixengine.dedup.DeduplicationService;
import com.fixengine.dedup.DuplicateResult;
import com.fixengine.error.BusinessErrorHandler;
import com.fixengine.error.ProtocolErrorHandler;
import com.fixengine.error.SystemErrorHandler;
import com.fixengine.event.DomainEvent;
import com.fixengine.event.OrderReceived;
import com.fixengine.mapper.Mapper;
import com.fixengine.metrics.LatencyTracker;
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

public class FixMessageHandler {
    private final Parser parser;
    private final ProtocolValidation protocolValidation;
    private final BusinessValidation businessValidation;
    private final DeduplicationService dedup;
    private final Mapper mapper;
    private final OrderRepository repository;
    private final EventPublisher eventPublisher;
    
    private final ProtocolErrorHandler protocolErrorHandler;
    private final BusinessErrorHandler businessErrorHandler;
    private final SystemErrorHandler systemErrorHandler;
    
    private final OutboundPort outboundPort;
    private final ExecutionReportBuilder executionReportBuilder;

    private final LatencyTracker parseTracker;
    private final LatencyTracker validationTracker;
    private final LatencyTracker e2eTracker;

    public FixMessageHandler(
            Parser parser,
            ProtocolValidation protocolValidation,
            BusinessValidation businessValidation,
            DeduplicationService dedup,
            Mapper mapper,
            OrderRepository repository,
            EventPublisher eventPublisher,
            ProtocolErrorHandler protocolErrorHandler,
            BusinessErrorHandler businessErrorHandler,
            SystemErrorHandler systemErrorHandler,
            OutboundPort outboundPort,
            ExecutionReportBuilder executionReportBuilder,
            LatencyTracker parseTracker,
            LatencyTracker validationTracker,
            LatencyTracker e2eTracker) {
        this.parser = parser;
        this.protocolValidation = protocolValidation;
        this.businessValidation = businessValidation;
        this.dedup = dedup;
        this.mapper = mapper;
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.protocolErrorHandler = protocolErrorHandler;
        this.businessErrorHandler = businessErrorHandler;
        this.systemErrorHandler = systemErrorHandler;
        this.outboundPort = outboundPort;
        this.executionReportBuilder = executionReportBuilder;
        this.parseTracker = parseTracker;
        this.validationTracker = validationTracker;
        this.e2eTracker = e2eTracker;
    }

    public void handle(ProcessingContext ctx) {
        try {
            long parseStart = System.nanoTime();
            RawMessage raw = parser.parse(ctx.getRawFix());
            ctx.setRawMessage(raw);
            if (parseTracker != null) parseTracker.recordLatency(System.nanoTime() - parseStart, raw.getMsgType());

            long valStart = System.nanoTime();
            protocolValidation.validate(raw);
            
            // Conditional business validation
            if ("D".equals(raw.getMsgType()) || "G".equals(raw.getMsgType()) || "F".equals(raw.getMsgType())) {
                businessValidation.validate(raw);
            }
            if (validationTracker != null) validationTracker.recordLatency(System.nanoTime() - valStart, raw.getMsgType());

            // Pure deduplication
            DuplicateResult dup = dedup.check(raw);
            if (dup.isDuplicate()) {
                if (dup.getCachedResponse() != null) {
                    outboundPort.sendExecutionReport(dup.getCachedResponse());
                }
                return;
            }

            DomainEvent event = mapper.map(raw);

            // Handle success path explicitly
            if (event instanceof OrderReceived) {
                Order order = ((OrderReceived) event).getOrder();
                ctx.setOrder(order);
                repository.save(order);
                
                ExecutionReport ack = executionReportBuilder.buildAck(order);
                outboundPort.sendExecutionReport(ack);
                dedup.saveResponse(raw.getClOrdId(), ack);
            }

            eventPublisher.publish(event);

        } catch (ParseException e) {
            protocolErrorHandler.handleParseError(e);
        } catch (ProtocolValidationException e) {
            protocolErrorHandler.handleProtocolError(e);
        } catch (BusinessValidationException e) {
            businessErrorHandler.handleBusinessError(e);
        } catch (Exception e) {
            systemErrorHandler.handleSystemError(e);
        } finally {
            if (e2eTracker != null) {
                String msgType = ctx.getRawMessage() != null ? ctx.getRawMessage().getMsgType() : "UNKNOWN";
                e2eTracker.recordLatency(System.nanoTime() - ctx.getStartTime(), msgType);
            }
        }
    }
}
