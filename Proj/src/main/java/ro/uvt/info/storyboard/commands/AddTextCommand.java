package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.TextView;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.ShotText;

public abstract class AddTextCommand implements Command<TextView> {

    private final Long shotId;

    protected AddTextCommand(Long shotId) {
        this.shotId = shotId;
    }

    protected abstract ShotText createText(CommandContext context, Shot shot);

    @Override
    public TextView execute(CommandContext context) {
        Shot shot = Lookup.shot(context, shotId);
        ShotText text = context.texts().save(createText(context, shot));
        shot.addText(text);
        return TreeMapper.toView(text);
    }
}
