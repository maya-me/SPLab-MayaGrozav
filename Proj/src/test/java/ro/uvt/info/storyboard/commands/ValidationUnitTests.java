package ro.uvt.info.storyboard.commands;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ro.uvt.info.storyboard.errors.BadRequestException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class ValidationUnitTests {

    @Test
    void longestAllowedTitleIsAccepted() {
        String title = "a".repeat(255);
        assertEquals(title, Validation.requireText("  " + title + "  ", "title"));
    }

    @Test
    void longerTitleIsRejected() {
        BadRequestException error = assertThrows(BadRequestException.class,
                () -> Validation.requireText("a".repeat(256), "title"));
        assertEquals("title must have at most 255 characters", error.getMessage());
    }

    @Test
    void optionalTextMayBeMissing() {
        assertNull(Validation.optionalText(null, "description"));
        assertThrows(BadRequestException.class, () -> Validation.optionalText("a".repeat(2001), "description"));
    }

    @Test
    void amountMustFitInTheDatabase() {
        BigDecimal largest = new BigDecimal("9999999999.99");
        assertEquals(largest, Validation.checkAmount(largest, "price"));
        assertThrows(BadRequestException.class,
                () -> Validation.checkAmount(new BigDecimal("9999999999.995"), "price"));
    }
}
