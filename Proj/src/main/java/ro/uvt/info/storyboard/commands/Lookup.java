package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Scene;

final class Lookup {

    private Lookup() {
    }

    static Film film(CommandContext context, Long id) {
        return context.films().findById(id)
                .orElseThrow(() -> new NotFoundException("Film " + id + " not found"));
    }

    static Scene scene(CommandContext context, Long id) {
        return context.scenes().findById(id)
                .orElseThrow(() -> new NotFoundException("Scene " + id + " not found"));
    }

    static Film filmOfScene(CommandContext context, Long sceneId) {
        return context.films().findBySceneId(sceneId)
                .orElseThrow(() -> new NotFoundException("Scene " + sceneId + " not found"));
    }

    static Prop prop(CommandContext context, Long id) {
        return context.props().findById(id)
                .orElseThrow(() -> new NotFoundException("Prop " + id + " not found"));
    }

    static CastMember castMember(CommandContext context, Long id) {
        return context.castMembers().findById(id)
                .orElseThrow(() -> new NotFoundException("Cast member " + id + " not found"));
    }
}
