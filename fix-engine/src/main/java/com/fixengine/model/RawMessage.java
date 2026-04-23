package com.fixengine.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RawMessage {
    private String rawData;
    private String clOrdId;
    private String msgType;
    private int seqNum;
    private String sessionId;
}
