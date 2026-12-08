package ro.uvt.info.storyboard.validation;

import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Sketch;

public class InsideGridValidator extends MarkerValidator {

    @Override
    protected void check(MarkerPlacement placement) {
        int x = placement.x();
        int y = placement.y();
        if (x < 0 || x >= Sketch.WIDTH || y < 0 || y >= Sketch.HEIGHT) {
            throw new BadRequestException("Cell (" + x + ", " + y + ") is outside the "
                    + Sketch.WIDTH + "x" + Sketch.HEIGHT + " grid");
        }
    }
}
