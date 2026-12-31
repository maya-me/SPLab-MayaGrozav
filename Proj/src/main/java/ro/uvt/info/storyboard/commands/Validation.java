package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.BadRequestException;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class Validation {

    static final int MAX_TITLE = 255;
    static final int MAX_TEXT = 2000;

    private static final BigDecimal AMOUNT_LIMIT = new BigDecimal("10000000000");

    private Validation() {
    }

    static String requireText(String value, String field) {
        return requireText(value, field, MAX_TITLE);
    }

    static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(field + " must not be empty");
        }
        return checkLength(value.trim(), field, maxLength);
    }

    static String optionalText(String value, String field) {
        return value == null ? null : checkLength(value, field, MAX_TEXT);
    }

    static BigDecimal checkAmount(BigDecimal value, String field) {
        if (value != null && value.setScale(2, RoundingMode.HALF_UP).compareTo(AMOUNT_LIMIT) >= 0) {
            throw new BadRequestException(field + " is too large");
        }
        return value;
    }

    private static String checkLength(String value, String field, int maxLength) {
        if (value.length() > maxLength) {
            throw new BadRequestException(field + " must have at most " + maxLength + " characters");
        }
        return value;
    }
}
