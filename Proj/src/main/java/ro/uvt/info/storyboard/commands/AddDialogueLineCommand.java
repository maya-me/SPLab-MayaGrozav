package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.StoryElement;

public class AddDialogueLineCommand extends AddElementCommand {

    private final String text;

    public AddDialogueLineCommand(Long sceneId, String text) {
        super(sceneId);
        this.text = text;
    }

    @Override
    protected StoryElement createElement() {
        return new DialogueLine(Validation.requireText(text, "text"));
    }
}
