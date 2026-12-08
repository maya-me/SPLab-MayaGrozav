package ro.uvt.info.storyboard.dto;

import ro.uvt.info.storyboard.model.PropType;

import java.math.BigDecimal;

public record PropRequest(String title, String details, BigDecimal price, PropType type) {
}
