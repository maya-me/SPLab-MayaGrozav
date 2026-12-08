package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Scene;

public class DeleteSceneCommand implements Command<Void> {

    private final Long sceneId;

    public DeleteSceneCommand(Long sceneId) {
        this.sceneId = sceneId;
    }

    @Override
    public Void execute(CommandContext context) {
        Film film = context.films().findBySceneId(sceneId)
                .orElseThrow(() -> new NotFoundException("Scene " + sceneId + " not found"));
        Scene scene = film.getScenes().stream()
                .filter(s -> s.getId().equals(sceneId))
                .findFirst()
                .orElseThrow();
        film.remove(scene);
        return null;
    }
}
