package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;

import java.util.List;

final class Usages {

    private Usages() {
    }

    static List<String> ofMarkers(CommandContext context, List<Marker> markers) {
        return markers.stream()
                .map(marker -> describe(context, marker))
                .distinct()
                .toList();
    }

    private static String describe(CommandContext context, Marker marker) {
        Shot shot = context.markers().findShotByMarkerId(marker.getId()).orElseThrow();
        Scene scene = context.scenes().findByElementId(shot.getId()).orElseThrow();
        return "Scene '" + scene.getTitle() + "', shot '" + shot.getTitle() + "'";
    }
}
