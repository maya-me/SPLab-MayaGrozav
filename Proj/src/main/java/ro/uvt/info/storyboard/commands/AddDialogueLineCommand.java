package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.StoryElement;

public class AddDialogueLineCommand extends AddElementCommand {

    private final String text;
    private final Long castMemberId;

    public AddDialogueLineCommand(Long sceneId, String text) {
        this(sceneId, text, null);
    }

    public AddDialogueLineCommand(Long sceneId, String text, Long castMemberId) {
        super(sceneId);
        this.text = text;
        this.castMemberId = castMemberId;
    }

    @Override
    protected StoryElement createElement(CommandContext context, Scene scene) {
        String checkedText = Validation.requireText(text, "text");
        if (castMemberId == null) {
            return new DialogueLine(checkedText);
        }
        CastMember member = Lookup.castMember(context, castMemberId);
        Film film = Lookup.filmOfScene(context, scene.getId());
        if (!film.getCastMembers().contains(member)) {
            throw new BadRequestException("Cast member " + castMemberId + " does not belong to this film");
        }
        return new DialogueLine(checkedText, member);
    }
}
