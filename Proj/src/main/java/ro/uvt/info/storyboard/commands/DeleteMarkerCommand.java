package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Shot;

public class DeleteMarkerCommand implements Command<Void> {

    private final Long markerId;

    public DeleteMarkerCommand(Long markerId) {
        this.markerId = markerId;
    }

    @Override
    public Void execute(CommandContext context) {
        Shot shot = context.markers().findShotByMarkerId(markerId)
                .orElseThrow(() -> new NotFoundException("Marker " + markerId + " not found"));
        Marker marker = shot.getMarkers().stream()
                .filter(m -> m.getId().equals(markerId))
                .findFirst()
                .orElseThrow();
        shot.removeMarker(marker);
        return null;
    }
}
