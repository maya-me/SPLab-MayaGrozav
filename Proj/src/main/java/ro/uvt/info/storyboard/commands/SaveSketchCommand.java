package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.SketchView;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.Sketch;

public class SaveSketchCommand implements Command<SketchView> {

    private final Long shotId;
    private final String bits;

    public SaveSketchCommand(Long shotId, String bits) {
        this.shotId = shotId;
        this.bits = bits;
    }

    @Override
    public SketchView execute(CommandContext context) {
        Shot shot = Lookup.shot(context, shotId);
        Sketch sketch;
        try {
            sketch = Sketch.fromBase64(bits);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
        shot.setSketch(sketch);
        return TreeMapper.toView(shotId, sketch);
    }
}
