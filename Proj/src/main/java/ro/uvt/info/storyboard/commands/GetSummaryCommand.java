package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.FilmSummary;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.visitors.BudgetVisitor;
import ro.uvt.info.storyboard.visitors.CastVisitor;
import ro.uvt.info.storyboard.visitors.RuntimeVisitor;

public class GetSummaryCommand implements Command<FilmSummary> {

    private final Long filmId;

    public GetSummaryCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public FilmSummary execute(CommandContext context) {
        Film film = Lookup.film(context, filmId);
        RuntimeVisitor runtime = new RuntimeVisitor();
        BudgetVisitor budget = new BudgetVisitor();
        CastVisitor cast = new CastVisitor();
        film.accept(runtime);
        film.accept(budget);
        film.accept(cast);
        return new FilmSummary(film.getId(), film.getTitle(), runtime.getResult(), budget.getResult(),
                cast.getResult());
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
