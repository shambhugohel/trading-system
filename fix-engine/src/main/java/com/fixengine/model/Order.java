package com.fixengine.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Order {
    private String clOrdId;
    private String symbol;
    private double price;
    private int quantity;
    private char side;
    private String sessionId;
}
