package com.fixengine.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Reject {
    private String reason;
    private String refMsgType;
    private int refTagId;
    private String sessionId;
}
