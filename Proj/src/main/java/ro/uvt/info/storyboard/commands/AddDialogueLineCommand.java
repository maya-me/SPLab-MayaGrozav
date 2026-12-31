package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.ShotText;

public class AddDialogueLineCommand extends AddTextCommand {

    private final String text;
    private final Long castMemberId;

    public AddDialogueLineCommand(Long shotId, String text) {
        this(shotId, text, null);
    }

    public AddDialogueLineCommand(Long shotId, String text, Long castMemberId) {
        super(shotId);
        this.text = text;
        this.castMemberId = castMemberId;
    }

    @Override
    protected ShotText createText(CommandContext context, Shot shot) {
        String checkedText = Validation.requireText(text, "text", Validation.MAX_TEXT);
        if (castMemberId == null) {
            return new DialogueLine(checkedText);
        }
        CastMember member = Lookup.castMember(context, castMemberId);
        Film film = Lookup.filmOfShot(context, shot.getId());
        if (!film.getCastMembers().contains(member)) {
            throw new BadRequestException("Cast member " + castMemberId + " does not belong to this film");
        }
        return new DialogueLine(checkedText, member);
    }
}
