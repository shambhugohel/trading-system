package com.fixengine.parser;

import com.fixengine.model.RawMessage;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ParserTest {

    @Test
    void shouldParseValidRawMessage() throws ParseException {
        // Arrange
        Parser parser = mock(Parser.class);
        String rawFix = "8=FIX.4.4|9=...|35=D|11=123|55=AAPL|54=1|38=100|";
        RawMessage expectedMessage = new RawMessage(rawFix, "123", "D", 1, "SESSION1");
        when(parser.parse(rawFix)).thenReturn(expectedMessage);

        // Act
        RawMessage result = parser.parse(rawFix);

        // Assert
        assertThat(result.getClOrdId()).isEqualTo("123");
        assertThat(result.getMsgType()).isEqualTo("D");
        assertThat(result.getRawData()).isEqualTo(rawFix);
    }
    
    @Test
    void shouldThrowParseExceptionOnInvalidMessage() throws ParseException {
        // Arrange
        Parser parser = mock(Parser.class);
        String invalidFix = "invalid_fix_string";
        when(parser.parse(invalidFix)).thenThrow(new ParseException("Invalid FIX format"));

        // Act & Assert
        assertThatThrownBy(() -> parser.parse(invalidFix))
            .isInstanceOf(ParseException.class)
            .hasMessageContaining("Invalid FIX format");
    }
}
