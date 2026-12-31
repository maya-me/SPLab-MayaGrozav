package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.FilmRequest;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Film;

public class CreateFilmCommand implements Command<FilmInfo> {

    private final FilmRequest request;

    public CreateFilmCommand(FilmRequest request) {
        this.request = request;
    }

    @Override
    public FilmInfo execute(CommandContext context) {
        String title = Validation.requireText(request.title(), "title");
        if (request.budgetCap() != null && request.budgetCap().signum() < 0) {
            throw new BadRequestException("budgetCap must not be negative");
        }
        Film film = context.films().save(new Film(title,
                Validation.optionalText(request.description(), "description"),
                Validation.checkAmount(request.budgetCap(), "budgetCap")));
        return TreeMapper.toInfo(film);
    }
}
