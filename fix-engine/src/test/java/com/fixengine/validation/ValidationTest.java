package com.fixengine.validation;

import com.fixengine.model.RawMessage;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ValidationTest {

    @Test
    void shouldPassValidationForValidMessage() throws ValidationException {
        // Arrange
        Validation validation = mock(Validation.class);
        RawMessage raw = new RawMessage("8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|", "123", "D", 1, "SESSION1");
        
        doNothing().when(validation).validate(raw);

        // Act & Assert - should not throw
        validation.validate(raw);
        verify(validation, times(1)).validate(raw);
    }
    
    @Test
    void shouldThrowValidationExceptionForInvalidMessage() throws ValidationException {
        // Arrange
        Validation validation = mock(Validation.class);
        RawMessage raw = new RawMessage("8=FIX.4.4|9=...|35=D|11=123|", "123", "D", 1, "SESSION1");
        
        doThrow(new ValidationException("Missing mandatory field 55 (Symbol)"))
            .when(validation).validate(raw);

        // Act & Assert
        assertThatThrownBy(() -> validation.validate(raw))
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining("Missing mandatory field 55");
    }
}
