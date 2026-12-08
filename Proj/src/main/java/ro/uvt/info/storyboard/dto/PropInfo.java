package ro.uvt.info.storyboard.dto;

import ro.uvt.info.storyboard.model.PropType;

import java.math.BigDecimal;

public record PropInfo(Long id, String title, String details, BigDecimal price, PropType type) {
}
