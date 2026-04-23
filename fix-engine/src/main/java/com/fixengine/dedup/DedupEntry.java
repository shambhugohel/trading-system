package com.fixengine.dedup;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Order;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DedupEntry {
    private Order order;
    private ExecutionReport response;
}
