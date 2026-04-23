package com.fixengine.mapper;

import com.fixengine.model.RawMessage;
import com.fixengine.event.DomainEvent;

public interface Mapper {
    DomainEvent map(RawMessage raw);
}
