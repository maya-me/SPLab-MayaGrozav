package ro.uvt.info.storyboard.commands;

import org.springframework.stereotype.Component;
import ro.uvt.info.storyboard.persistence.FilmRepository;
import ro.uvt.info.storyboard.persistence.SceneRepository;
import ro.uvt.info.storyboard.persistence.StoryElementRepository;

@Component
public class CommandContext {

    private final FilmRepository films;
    private final SceneRepository scenes;
    private final StoryElementRepository elements;

    public CommandContext(FilmRepository films, SceneRepository scenes, StoryElementRepository elements) {
        this.films = films;
        this.scenes = scenes;
        this.elements = elements;
    }

    public FilmRepository films() {
        return films;
    }

    public SceneRepository scenes() {
        return scenes;
    }

    public StoryElementRepository elements() {
        return elements;
    }
}
