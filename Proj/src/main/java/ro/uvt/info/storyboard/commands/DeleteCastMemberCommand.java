package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.errors.ConflictException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Scene;

import java.util.ArrayList;
import java.util.List;

public class DeleteCastMemberCommand implements Command<Void> {

    private final Long castMemberId;

    public DeleteCastMemberCommand(Long castMemberId) {
        this.castMemberId = castMemberId;
    }

    @Override
    public Void execute(CommandContext context) {
        CastMember member = Lookup.castMember(context, castMemberId);
        List<String> usedIn = new ArrayList<>(context.dialogueLines().findByCastMemberId(castMemberId).stream()
                .map(line -> describe(context, line))
                .toList());
        usedIn.addAll(Usages.ofMarkers(context, context.markers().findByCastMemberId(castMemberId)));
        if (!usedIn.isEmpty()) {
            throw new ConflictException("Cast member " + castMemberId + " is still used", usedIn);
        }
        Film film = context.films().findByCastMemberId(castMemberId).orElseThrow();
        film.removeCastMember(member);
        return null;
    }

    private String describe(CommandContext context, DialogueLine line) {
        Scene scene = context.scenes().findByElementId(line.getId()).orElseThrow();
        return "Scene '" + scene.getTitle() + "': " + line.getText();
    }
}
