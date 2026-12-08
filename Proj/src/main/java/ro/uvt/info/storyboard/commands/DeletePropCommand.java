package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Prop;

public class DeletePropCommand implements Command<Void> {

    private final Long propId;

    public DeletePropCommand(Long propId) {
        this.propId = propId;
    }

    @Override
    public Void execute(CommandContext context) {
        Prop prop = Lookup.prop(context, propId);
        Film film = context.films().findByPropId(propId).orElseThrow();
        film.removeProp(prop);
        return null;
    }
}
