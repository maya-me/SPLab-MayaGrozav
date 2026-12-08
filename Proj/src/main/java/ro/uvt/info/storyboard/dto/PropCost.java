package ro.uvt.info.storyboard.dto;

import ro.uvt.info.storyboard.model.PropType;

import java.math.BigDecimal;

public record PropCost(Long propId, String title, PropType type, BigDecimal price, int quantity, BigDecimal cost) {
}
