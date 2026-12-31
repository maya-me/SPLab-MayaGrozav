package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.ShotText;
import ro.uvt.info.storyboard.model.StageDirection;

public class AddStageDirectionCommand extends AddTextCommand {

    private final String text;

    public AddStageDirectionCommand(Long shotId, String text) {
        super(shotId);
        this.text = text;
    }

    @Override
    protected ShotText createText(CommandContext context, Shot shot) {
        return new StageDirection(Validation.requireText(text, "text", Validation.MAX_TEXT));
    }
}
