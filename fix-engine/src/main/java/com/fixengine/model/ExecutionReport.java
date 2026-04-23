package com.fixengine.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionReport {
    private String clOrdId;
    private String execId;
    private char ordStatus;
    private char execType;
    private int leavesQty;
    private int cumQty;
    private String sessionId;
}
