package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.FilmExport;
import ro.uvt.info.storyboard.visitors.ExportVisitor;

public class ExportFilmCommand implements Command<FilmExport> {

    private final Long filmId;

    public ExportFilmCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public FilmExport execute(CommandContext context) {
        ExportVisitor visitor = new ExportVisitor();
        Lookup.film(context, filmId).accept(visitor);
        return visitor.getResult();
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
