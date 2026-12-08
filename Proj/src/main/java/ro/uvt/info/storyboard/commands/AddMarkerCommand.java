package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.MarkerRequest;
import ro.uvt.info.storyboard.dto.MarkerView;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.validation.MarkerPlacement;
import ro.uvt.info.storyboard.validation.MarkerValidator;

public class AddMarkerCommand implements Command<MarkerView> {

    private final Long shotId;
    private final MarkerRequest request;

    public AddMarkerCommand(Long shotId, MarkerRequest request) {
        this.shotId = shotId;
        this.request = request;
    }

    @Override
    public MarkerView execute(CommandContext context) {
        Shot shot = Lookup.shot(context, shotId);
        if (request.x() == null || request.y() == null) {
            throw new BadRequestException("x and y are required");
        }
        if ((request.propId() == null) == (request.castMemberId() == null)) {
            throw new BadRequestException("exactly one of propId or castMemberId must be set");
        }
        Scene scene = context.scenes().findByElementId(shotId).orElseThrow();
        Film film = Lookup.filmOfScene(context, scene.getId());
        Prop prop = request.propId() == null ? null : Lookup.prop(context, request.propId());
        CastMember member = request.castMemberId() == null ? null : Lookup.castMember(context, request.castMemberId());

        MarkerValidator.defaultChain()
                .validate(new MarkerPlacement(film, shot, prop, member, request.x(), request.y()));

        Marker marker = context.markers().save(new Marker(request.x(), request.y(), prop, member));
        shot.addMarker(marker);
        return TreeMapper.toView(marker);
    }
}
