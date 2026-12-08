package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.Shot;

public class DeleteSketchCommand implements Command<Void> {

    private final Long shotId;

    public DeleteSketchCommand(Long shotId) {
        this.shotId = shotId;
    }

    @Override
    public Void execute(CommandContext context) {
        Shot shot = Lookup.shot(context, shotId);
        if (shot.getSketch() == null) {
            throw new NotFoundException("Shot " + shotId + " has no sketch");
        }
        shot.setSketch(null);
        return null;
    }
}
