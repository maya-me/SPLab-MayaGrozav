package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.SceneTree;
import ro.uvt.info.storyboard.dto.TreeMapper;

public class GetSceneCommand implements Command<SceneTree> {

    private final Long sceneId;

    public GetSceneCommand(Long sceneId) {
        this.sceneId = sceneId;
    }

    @Override
    public SceneTree execute(CommandContext context) {
        return TreeMapper.toTree(Lookup.scene(context, sceneId));
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
