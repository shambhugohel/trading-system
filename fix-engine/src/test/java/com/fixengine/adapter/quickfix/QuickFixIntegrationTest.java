package com.fixengine.adapter.quickfix;

import com.fixengine.dedup.DeduplicationService;
import com.fixengine.dedup.DuplicateResult;
import com.fixengine.error.BusinessErrorHandler;
import com.fixengine.error.ProtocolErrorHandler;
import com.fixengine.error.SystemErrorHandler;
import com.fixengine.event.OrderReceived;
import com.fixengine.mapper.Mapper;
import com.fixengine.metrics.LatencyTracker;
import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Order;
import com.fixengine.model.RawMessage;
import com.fixengine.outbound.ExecutionReportBuilder;
import com.fixengine.parser.SimpleParser;
import com.fixengine.pipeline.EventPublisher;
import com.fixengine.pipeline.FixMessageHandler;
import com.fixengine.queue.FixEngineWorker;
import com.fixengine.queue.InboundQueue;
import com.fixengine.repository.OrderRepository;
import com.fixengine.validation.BusinessValidation;
import com.fixengine.validation.ProtocolValidation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import quickfix.*;
import quickfix.field.*;
import quickfix.fix44.NewOrderSingle;

import java.io.File;
import java.io.FileWriter;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class QuickFixIntegrationTest {

    private SocketAcceptor acceptor;
    private SocketInitiator initiator;
    private Thread workerThread;
    private FixEngineWorker worker;
    private CountDownLatch messageReceivedLatch;
    
    // Stubs
    private ProtocolValidation protocolValidation = mock(ProtocolValidation.class);
    private BusinessValidation businessValidation = mock(BusinessValidation.class);
    private DeduplicationService dedup = mock(DeduplicationService.class);
    private Mapper mapper = mock(Mapper.class);
    private OrderRepository repository = mock(OrderRepository.class);
    private EventPublisher eventPublisher = mock(EventPublisher.class);
    private ProtocolErrorHandler protocolErrorHandler = mock(ProtocolErrorHandler.class);
    private BusinessErrorHandler businessErrorHandler = mock(BusinessErrorHandler.class);
    private SystemErrorHandler systemErrorHandler = mock(SystemErrorHandler.class);

    private File initiatorCfgFile;

    @BeforeEach
    void setUp() throws Exception {
        // Setup config files
        File acceptorCfg = File.createTempFile("acceptor", ".cfg");
        try (FileWriter fw = new FileWriter(acceptorCfg)) {
            fw.write("[DEFAULT]\nConnectionType=acceptor\nStartTime=00:00:00\nEndTime=00:00:00\nHeartBtInt=30\nUseDataDictionary=N\n");
            fw.write("[SESSION]\nBeginString=FIX.4.4\nSenderCompID=SERVER\nTargetCompID=CLIENT\nSocketAcceptPort=9876\n");
        }
        
        initiatorCfgFile = File.createTempFile("initiator", ".cfg");
        try (FileWriter fw = new FileWriter(initiatorCfgFile)) {
            fw.write("[DEFAULT]\nConnectionType=initiator\nStartTime=00:00:00\nEndTime=00:00:00\nHeartBtInt=30\nReconnectInterval=1\nUseDataDictionary=N\n");
            fw.write("[SESSION]\nBeginString=FIX.4.4\nSenderCompID=CLIENT\nTargetCompID=SERVER\nSocketConnectPort=9876\nSocketConnectHost=localhost\n");
        }

        // Engine Setup
        InboundQueue queue = new InboundQueue(1024);
        QuickFixApplication serverApp = new QuickFixApplication(queue);
        
        FixMessageConverter converter = new FixMessageConverter();
        FixOutboundAdapter outboundAdapter = new FixOutboundAdapter(converter);
        
        ExecutionReportBuilder builder = order -> new ExecutionReport(order.getClOrdId(), "EXEC1", '0', '0', 0, 0, order.getSessionId());

        FixMessageHandler handler = new FixMessageHandler(
            new SimpleParser(), protocolValidation, businessValidation, dedup, mapper, repository, eventPublisher, 
            protocolErrorHandler, businessErrorHandler, systemErrorHandler, outboundAdapter, builder,
            new LatencyTracker(), new LatencyTracker(), new LatencyTracker()
        );

        worker = new FixEngineWorker(queue, handler);
        workerThread = new Thread(worker);
        workerThread.start();

        // Start Acceptor
        SessionSettings acceptorSettings = new SessionSettings(acceptorCfg.getAbsolutePath());
        MessageStoreFactory acceptorStoreFactory = new MemoryStoreFactory();
        LogFactory acceptorLogFactory = new ScreenLogFactory(true, true, true, false);
        MessageFactory messageFactory = new DefaultMessageFactory();
        acceptor = new SocketAcceptor(serverApp, acceptorStoreFactory, acceptorSettings, acceptorLogFactory, messageFactory);
        acceptor.start();

        // Setup mock behavior for the pipeline
        when(dedup.check(any())).thenReturn(new DuplicateResult(false, null));
        Order order = new Order("ORD1", "AAPL", 150.0, 100, '1', "FIX.4.4:SERVER->CLIENT");
        when(mapper.map(any())).thenReturn(new OrderReceived(order));

        messageReceivedLatch = new CountDownLatch(1);
    }

    @AfterEach
    void tearDown() {
        if (initiator != null) initiator.stop();
        if (acceptor != null) acceptor.stop();
        if (worker != null) worker.stop();
        if (workerThread != null) workerThread.interrupt();
    }

    @Test
    void testEndToEndFixFlow() throws Exception {
        // Initiator App
        Application clientApp = new ApplicationAdapter() {
            @Override
            public void fromApp(Message message, SessionID sessionId) throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, UnsupportedMessageType {
                System.out.println("CLIENT RECEIVED: " + message);
                if ("8".equals(message.getHeader().getString(35))) {
                    messageReceivedLatch.countDown();
                }
            }
        };

        // Start Initiator
        SessionSettings initiatorSettings = new SessionSettings(initiatorCfgFile.getAbsolutePath()); 
        MessageStoreFactory initiatorStoreFactory = new MemoryStoreFactory();
        LogFactory initiatorLogFactory = new ScreenLogFactory(true, true, true, false);
        MessageFactory messageFactory = new DefaultMessageFactory();
        initiator = new SocketInitiator(clientApp, initiatorStoreFactory, initiatorSettings, initiatorLogFactory, messageFactory);
        initiator.start();

        // Wait for logon
        Thread.sleep(2000);
        
        SessionID clientSessionId = new SessionID("FIX.4.4", "CLIENT", "SERVER");
        
        // Send Order
        NewOrderSingle order = new NewOrderSingle(
            new ClOrdID("ORD1"), new Side(Side.BUY), new TransactTime(), new OrdType(OrdType.LIMIT)
        );
        order.set(new Symbol("AAPL"));
        order.set(new OrderQty(100));
        order.set(new Price(150.0));
        
        Session.sendToTarget(order, clientSessionId);
        
        // Wait for ExecutionReport ACK to travel back
        boolean received = messageReceivedLatch.await(5, TimeUnit.SECONDS);
        assertThat(received).isTrue();
    }
}
