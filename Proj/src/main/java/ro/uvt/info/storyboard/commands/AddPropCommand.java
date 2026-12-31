package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.PropInfo;
import ro.uvt.info.storyboard.dto.PropRequest;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Prop;

public class AddPropCommand implements Command<PropInfo> {

    private final Long filmId;
    private final PropRequest request;

    public AddPropCommand(Long filmId, PropRequest request) {
        this.filmId = filmId;
        this.request = request;
    }

    @Override
    public PropInfo execute(CommandContext context) {
        Film film = Lookup.film(context, filmId);
        String title = Validation.requireText(request.title(), "title");
        if (request.price() == null || request.price().signum() < 0) {
            throw new BadRequestException("price must be zero or positive");
        }
        if (request.type() == null) {
            throw new BadRequestException("type must be PROP or BACKGROUND");
        }
        Prop prop = context.props().save(new Prop(title,
                Validation.optionalText(request.details(), "details"),
                Validation.checkAmount(request.price(), "price"), request.type()));
        film.addProp(prop);
        return TreeMapper.toInfo(prop);
    }
}
