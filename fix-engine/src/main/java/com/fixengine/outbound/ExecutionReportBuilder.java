package com.fixengine.outbound;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Order;

public interface ExecutionReportBuilder {
    /**
     * Builds an ExecutionReport (MsgType=8) acknowledging a new order.
     * Should populate ExecID, OrdStatus=NEW, ExecType=NEW, LeavesQty, CumQty.
     */
    ExecutionReport buildAck(Order order);
}
