package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.ShotView;
import ro.uvt.info.storyboard.dto.TreeMapper;

public class GetShotCommand implements Command<ShotView> {

    private final Long shotId;

    public GetShotCommand(Long shotId) {
        this.shotId = shotId;
    }

    @Override
    public ShotView execute(CommandContext context) {
        return TreeMapper.toView(Lookup.shot(context, shotId));
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
