package ro.uvt.info.storyboard.commands;

import org.springframework.stereotype.Component;
import ro.uvt.info.storyboard.persistence.CastMemberRepository;
import ro.uvt.info.storyboard.persistence.DialogueLineRepository;
import ro.uvt.info.storyboard.persistence.FilmRepository;
import ro.uvt.info.storyboard.persistence.MarkerRepository;
import ro.uvt.info.storyboard.persistence.PropRepository;
import ro.uvt.info.storyboard.persistence.SceneRepository;
import ro.uvt.info.storyboard.persistence.ShotRepository;
import ro.uvt.info.storyboard.persistence.ShotTextRepository;

@Component
public class CommandContext {

    private final FilmRepository films;
    private final SceneRepository scenes;
    private final ShotRepository shots;
    private final ShotTextRepository texts;
    private final DialogueLineRepository dialogueLines;
    private final PropRepository props;
    private final CastMemberRepository castMembers;
    private final MarkerRepository markers;

    public CommandContext(FilmRepository films, SceneRepository scenes, ShotRepository shots,
                          ShotTextRepository texts,
                          DialogueLineRepository dialogueLines, PropRepository props,
                          CastMemberRepository castMembers, MarkerRepository markers) {
        this.films = films;
        this.scenes = scenes;
        this.shots = shots;
        this.texts = texts;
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

    public ShotRepository shots() {
        return shots;
    }

    public ShotTextRepository texts() {
        return texts;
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
