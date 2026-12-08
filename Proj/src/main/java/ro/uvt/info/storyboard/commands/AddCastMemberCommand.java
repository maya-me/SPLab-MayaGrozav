package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.CastMemberInfo;
import ro.uvt.info.storyboard.dto.CastMemberRequest;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.Film;

public class AddCastMemberCommand implements Command<CastMemberInfo> {

    private final Long filmId;
    private final CastMemberRequest request;

    public AddCastMemberCommand(Long filmId, CastMemberRequest request) {
        this.filmId = filmId;
        this.request = request;
    }

    @Override
    public CastMemberInfo execute(CommandContext context) {
        Film film = Lookup.film(context, filmId);
        CastMember member = context.castMembers().save(new CastMember(Validation.requireText(request.name(), "name")));
        film.addCastMember(member);
        return TreeMapper.toInfo(member);
    }
}
