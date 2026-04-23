package com.fixengine.adapter.quickfix;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Reject;
import quickfix.Message;
import quickfix.field.*;
import quickfix.fix44.MessageCracker;

public class FixMessageConverter extends MessageCracker {

    public quickfix.fix44.ExecutionReport toQuickFix(ExecutionReport domainReport) {
        quickfix.fix44.ExecutionReport fixReport = new quickfix.fix44.ExecutionReport(
            new OrderID(domainReport.getExecId()), 
            new ExecID(domainReport.getExecId()),
            new ExecType(domainReport.getExecType()),
            new OrdStatus(domainReport.getOrdStatus()),
            new Side(quickfix.field.Side.BUY), // Simplified for now
            new LeavesQty(domainReport.getLeavesQty()),
            new CumQty(domainReport.getCumQty()),
            new AvgPx(0)
        );
        // Note: Target fields should ideally map from the domain model perfectly
        return fixReport;
    }

    public quickfix.fix44.Reject toQuickFix(Reject domainReject) {
        quickfix.fix44.Reject fixReject = new quickfix.fix44.Reject(
            new RefSeqNum(domainReject.getRefTagId())
        );
        fixReject.set(new Text(domainReject.getReason()));
        fixReject.set(new RefMsgType(domainReject.getRefMsgType()));
        return fixReject;
    }
}
