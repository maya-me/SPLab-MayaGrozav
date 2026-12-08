package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.BadRequestException;

final class Validation {

    private Validation() {
    }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(field + " must not be empty");
        }
        return value.trim();
    }
}
