package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.FilmTree;
import ro.uvt.info.storyboard.dto.TreeMapper;

public class GetFilmTreeCommand implements Command<FilmTree> {

    private final Long filmId;

    public GetFilmTreeCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public FilmTree execute(CommandContext context) {
        return TreeMapper.toTree(Lookup.film(context, filmId));
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
