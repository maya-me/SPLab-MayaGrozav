package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.StoryElement;

public class AddShotCommand extends AddElementCommand {

    private final String title;
    private final int durationSec;

    public AddShotCommand(Long sceneId, String title, int durationSec) {
        super(sceneId);
        this.title = title;
        this.durationSec = durationSec;
    }

    @Override
    protected StoryElement createElement(CommandContext context, Scene scene) {
        if (durationSec <= 0) {
            throw new BadRequestException("durationSec must be positive");
        }
        return new Shot(Validation.requireText(title, "title"), durationSec);
    }
}
