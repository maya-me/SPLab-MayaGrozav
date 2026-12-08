package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.StoryElement;

public class DeleteElementCommand implements Command<Void> {

    private final Long elementId;

    public DeleteElementCommand(Long elementId) {
        this.elementId = elementId;
    }

    @Override
    public Void execute(CommandContext context) {
        Scene scene = context.scenes().findByElementId(elementId)
                .orElseThrow(() -> new NotFoundException("Element " + elementId + " not found"));
        StoryElement element = scene.getElements().stream()
                .filter(e -> e.getId().equals(elementId))
                .findFirst()
                .orElseThrow();
        scene.remove(element);
        return null;
    }
}
