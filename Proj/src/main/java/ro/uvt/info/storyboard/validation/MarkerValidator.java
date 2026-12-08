package ro.uvt.info.storyboard.validation;

public abstract class MarkerValidator {

    private MarkerValidator next;

    public static MarkerValidator defaultChain() {
        MarkerValidator first = new InsideGridValidator();
        first.linkWith(new BelongsToFilmValidator())
                .linkWith(new SingleBackgroundValidator())
                .linkWith(new BudgetCapValidator());
        return first;
    }

    public MarkerValidator linkWith(MarkerValidator next) {
        this.next = next;
        return next;
    }

    public void validate(MarkerPlacement placement) {
        check(placement);
        if (next != null) {
            next.validate(placement);
        }
    }

    protected abstract void check(MarkerPlacement placement);
}
