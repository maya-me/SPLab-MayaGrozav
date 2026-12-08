package ro.uvt.info.storyboard.commands;

public class DeleteFilmCommand implements Command<Void> {

    private final Long filmId;

    public DeleteFilmCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public Void execute(CommandContext context) {
        context.films().delete(Lookup.film(context, filmId));
        return null;
    }
}
