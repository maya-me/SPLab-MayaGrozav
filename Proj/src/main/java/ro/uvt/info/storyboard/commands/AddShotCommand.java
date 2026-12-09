package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.ShotView;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;

public class AddShotCommand implements Command<ShotView> {

    private final Long sceneId;
    private final String title;
    private final int durationSec;

    public AddShotCommand(Long sceneId, String title, int durationSec) {
        this.sceneId = sceneId;
        this.title = title;
        this.durationSec = durationSec;
    }

    @Override
    public ShotView execute(CommandContext context) {
        Scene scene = Lookup.scene(context, sceneId);
        if (durationSec <= 0) {
            throw new BadRequestException("durationSec must be positive");
        }
        Shot shot = context.shots().save(new Shot(Validation.requireText(title, "title"), durationSec));
        scene.add(shot);
        return TreeMapper.toView(shot);
    }
}
