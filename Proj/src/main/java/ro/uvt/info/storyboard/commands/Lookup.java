package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.Film;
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
}
