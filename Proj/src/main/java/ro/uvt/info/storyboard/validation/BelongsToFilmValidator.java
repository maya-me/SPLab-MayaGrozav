package ro.uvt.info.storyboard.validation;

import ro.uvt.info.storyboard.errors.BadRequestException;

public class BelongsToFilmValidator extends MarkerValidator {

    @Override
    protected void check(MarkerPlacement placement) {
        if (placement.prop() != null && !placement.film().getProps().contains(placement.prop())) {
            throw new BadRequestException("Prop '" + placement.prop().getTitle() + "' does not belong to this film");
        }
        if (placement.castMember() != null && !placement.film().getCastMembers().contains(placement.castMember())) {
            throw new BadRequestException("Cast member '" + placement.castMember().getName()
                    + "' does not belong to this film");
        }
    }
}
