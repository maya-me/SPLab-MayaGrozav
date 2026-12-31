package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.SceneRequest;
import ro.uvt.info.storyboard.dto.SceneTree;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Scene;

public class AddSceneCommand implements Command<SceneTree> {

    private final Long filmId;
    private final SceneRequest request;

    public AddSceneCommand(Long filmId, SceneRequest request) {
        this.filmId = filmId;
        this.request = request;
    }

    @Override
    public SceneTree execute(CommandContext context) {
        Film film = Lookup.film(context, filmId);
        Scene scene = context.scenes().save(
                new Scene(Validation.requireText(request.title(), "title"),
                        Validation.optionalText(request.description(), "description")));
        film.add(scene);
        return TreeMapper.toTree(scene);
    }
}