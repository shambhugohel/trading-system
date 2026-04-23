package com.fixengine.pipeline;

import com.fixengine.dedup.DeduplicationService;
import com.fixengine.error.ErrorHandler;
import com.fixengine.event.DomainEvent;
import com.fixengine.mapper.Mapper;
import com.fixengine.metrics.LatencyTracker;
import com.fixengine.model.RawMessage;
import com.fixengine.parser.ParseException;
import com.fixengine.parser.Parser;
import com.fixengine.repository.OrderRepository;
import com.fixengine.session.Session;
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
    private final ErrorHandler errorHandler;
    private final Session session;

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
            ErrorHandler errorHandler,
            Session session,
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
        this.errorHandler = errorHandler;
        this.session = session;
        this.parseTracker = parseTracker;
        this.validationTracker = validationTracker;
        this.e2eTracker = e2eTracker;
    }

    public void handle(String rawFix) {
        long e2eStart = System.nanoTime();
        try {
            long parseStart = System.nanoTime();
            RawMessage raw = parser.parse(rawFix);
            if (parseTracker != null) parseTracker.recordLatency(System.nanoTime() - parseStart);

            long valStart = System.nanoTime();
            protocolValidation.validate(raw);
            businessValidation.validate(raw);
            if (validationTracker != null) validationTracker.recordLatency(System.nanoTime() - valStart);

            if (dedup.handleDuplicate(raw, session)) {
                return; // Duplicate detected, replay handled internally if possible
            }

            DomainEvent event = mapper.map(raw);

            repository.save(event);

            eventPublisher.publish(event);

        } catch (ParseException e) {
            errorHandler.handleParseError(e);
        } catch (ProtocolValidationException e) {
            errorHandler.handleProtocolError(e);
        } catch (BusinessValidationException e) {
            errorHandler.handleBusinessError(e);
        } catch (Exception e) {
            errorHandler.handleSystemError(e);
        } finally {
            if (e2eTracker != null) {
                e2eTracker.recordLatency(System.nanoTime() - e2eStart);
            }
        }
    }
}
