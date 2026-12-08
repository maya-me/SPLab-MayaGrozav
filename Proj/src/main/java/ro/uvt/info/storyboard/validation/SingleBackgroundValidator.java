package ro.uvt.info.storyboard.validation;

import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.PropType;

public class SingleBackgroundValidator extends MarkerValidator {

    @Override
    protected void check(MarkerPlacement placement) {
        if (placement.prop() == null || placement.prop().getType() != PropType.BACKGROUND) {
            return;
        }
        for (Marker marker : placement.shot().getMarkers()) {
            if (marker.getProp() != null && marker.getProp().getType() == PropType.BACKGROUND) {
                throw new BadRequestException("Shot already has background '" + marker.getProp().getTitle() + "'");
            }
        }
    }
}
