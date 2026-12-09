package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;

public class DeleteShotCommand implements Command<Void> {

    private final Long shotId;

    public DeleteShotCommand(Long shotId) {
        this.shotId = shotId;
    }

    @Override
    public Void execute(CommandContext context) {
        Shot shot = Lookup.shot(context, shotId);
        Scene scene = Lookup.sceneOfShot(context, shotId);
        scene.remove(shot);
        return null;
    }
}
