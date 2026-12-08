package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.model.Film;

public class DeleteFilmCommand implements Command<Void> {

    private final Long filmId;

    public DeleteFilmCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public Void execute(CommandContext context) {
        Film film = Lookup.film(context, filmId);
        film.clearScenes();
        context.films().flush();
        context.films().delete(film);
        return null;
    }
}
