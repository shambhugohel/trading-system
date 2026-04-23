package com.fixengine.mapper;

import com.fixengine.event.DomainEvent;
import com.fixengine.event.OrderReceived;
import com.fixengine.model.Order;
import com.fixengine.model.RawMessage;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MapperTest {

    @Test
    void shouldMapRawMessageToDomainEvent() {
        // Arrange
        Mapper mapper = mock(Mapper.class);
        RawMessage raw = new RawMessage("8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|", "123", "D", 1, "SESSION1");
        Order order = new Order("123", "AAPL", 0.0, 100, '1', "SESSION1");
        DomainEvent expectedEvent = new OrderReceived(order);
        
        when(mapper.map(raw)).thenReturn(expectedEvent);

        // Act
        DomainEvent result = mapper.map(raw);

        // Assert
        assertThat(result).isInstanceOf(OrderReceived.class);
        OrderReceived received = (OrderReceived) result;
        assertThat(received.getOrder().getClOrdId()).isEqualTo("123");
        assertThat(received.getOrder().getSymbol()).isEqualTo("AAPL");
        assertThat(received.getOrder().getQuantity()).isEqualTo(100);
    }
}
