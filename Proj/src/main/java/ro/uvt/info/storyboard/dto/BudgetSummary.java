package ro.uvt.info.storyboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record BudgetSummary(BigDecimal cap, BigDecimal total, Boolean withinCap, List<PropCost> props,
                            List<String> unusedProps) {
}
