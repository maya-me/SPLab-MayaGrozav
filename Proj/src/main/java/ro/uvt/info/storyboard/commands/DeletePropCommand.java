package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.ConflictException;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Prop;

import java.util.List;

public class DeletePropCommand implements Command<Void> {

    private final Long propId;

    public DeletePropCommand(Long propId) {
        this.propId = propId;
    }

    @Override
    public Void execute(CommandContext context) {
        Prop prop = Lookup.prop(context, propId);
        List<String> usedIn = Usages.ofMarkers(context, context.markers().findByPropId(propId));
        if (!usedIn.isEmpty()) {
            throw new ConflictException("Prop " + propId + " is still used", usedIn);
        }
        Film film = context.films().findByPropId(propId).orElseThrow();
        film.removeProp(prop);
        return null;
    }
}
