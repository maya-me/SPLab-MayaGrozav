package ro.uvt.info.storyboard.validation;

import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.visitors.BudgetVisitor;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class BudgetCapValidator extends MarkerValidator {

    @Override
    protected void check(MarkerPlacement placement) {
        BigDecimal cap = placement.film().getBudgetCap();
        if (placement.prop() == null || cap == null) {
            return;
        }
        BudgetVisitor budget = new BudgetVisitor(placement.shot(), placement.prop());
        placement.film().accept(budget);
        BigDecimal total = budget.getTotal();
        if (total.compareTo(cap) > 0) {
            throw new BadRequestException("Budget cap " + money(cap) + " exceeded: total would be " + money(total));
        }
    }

    private static String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
