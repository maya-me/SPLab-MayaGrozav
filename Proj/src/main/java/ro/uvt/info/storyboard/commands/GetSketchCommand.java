package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.SketchView;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.Shot;

public class GetSketchCommand implements Command<SketchView> {

    private final Long shotId;

    public GetSketchCommand(Long shotId) {
        this.shotId = shotId;
    }

    @Override
    public SketchView execute(CommandContext context) {
        Shot shot = Lookup.shot(context, shotId);
        if (shot.getSketch() == null) {
            throw new NotFoundException("Shot " + shotId + " has no sketch");
        }
        return TreeMapper.toView(shotId, shot.getSketch());
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
