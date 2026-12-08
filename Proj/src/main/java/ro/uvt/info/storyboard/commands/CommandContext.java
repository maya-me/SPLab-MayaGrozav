package ro.uvt.info.storyboard.commands;

import org.springframework.stereotype.Component;
import ro.uvt.info.storyboard.persistence.CastMemberRepository;
import ro.uvt.info.storyboard.persistence.DialogueLineRepository;
import ro.uvt.info.storyboard.persistence.FilmRepository;
import ro.uvt.info.storyboard.persistence.MarkerRepository;
import ro.uvt.info.storyboard.persistence.PropRepository;
import ro.uvt.info.storyboard.persistence.SceneRepository;
import ro.uvt.info.storyboard.persistence.StoryElementRepository;

@Component
public class CommandContext {

    private final FilmRepository films;
    private final SceneRepository scenes;
    private final StoryElementRepository elements;
    private final DialogueLineRepository dialogueLines;
    private final PropRepository props;
    private final CastMemberRepository castMembers;
    private final MarkerRepository markers;

    public CommandContext(FilmRepository films, SceneRepository scenes, StoryElementRepository elements,
                          DialogueLineRepository dialogueLines, PropRepository props,
                          CastMemberRepository castMembers, MarkerRepository markers) {
        this.films = films;
        this.scenes = scenes;
        this.elements = elements;
        this.dialogueLines = dialogueLines;
        this.props = props;
        this.castMembers = castMembers;
        this.markers = markers;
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

    public DialogueLineRepository dialogueLines() {
        return dialogueLines;
    }

    public PropRepository props() {
        return props;
    }

    public CastMemberRepository castMembers() {
        return castMembers;
    }

    public MarkerRepository markers() {
        return markers;
    }
}
