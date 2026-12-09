package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.ShotText;

public class DeleteTextCommand implements Command<Void> {

    private final Long textId;

    public DeleteTextCommand(Long textId) {
        this.textId = textId;
    }

    @Override
    public Void execute(CommandContext context) {
        Shot shot = context.shots().findByTextId(textId)
                .orElseThrow(() -> new NotFoundException("Text " + textId + " not found"));
        ShotText text = shot.getTexts().stream()
                .filter(t -> t.getId().equals(textId))
                .findFirst()
                .orElseThrow();
        shot.removeText(text);
        return null;
    }
}
