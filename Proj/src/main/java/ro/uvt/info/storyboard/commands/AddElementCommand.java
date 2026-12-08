package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.ElementView;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.StoryElement;

public abstract class AddElementCommand implements Command<ElementView> {

    private final Long sceneId;

    protected AddElementCommand(Long sceneId) {
        this.sceneId = sceneId;
    }

    protected abstract StoryElement createElement(CommandContext context, Scene scene);

    @Override
    public ElementView execute(CommandContext context) {
        Scene scene = Lookup.scene(context, sceneId);
        StoryElement element = context.elements().save(createElement(context, scene));
        scene.add(element);
        return TreeMapper.toView(element);
    }
}
