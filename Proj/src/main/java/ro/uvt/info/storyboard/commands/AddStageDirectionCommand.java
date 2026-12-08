package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.model.StageDirection;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.StoryElement;

public class AddStageDirectionCommand extends AddElementCommand {

    private final String text;

    public AddStageDirectionCommand(Long sceneId, String text) {
        super(sceneId);
        this.text = text;
    }

    @Override
    protected StoryElement createElement(CommandContext context, Scene scene) {
        return new StageDirection(Validation.requireText(text, "text"));
    }
}
