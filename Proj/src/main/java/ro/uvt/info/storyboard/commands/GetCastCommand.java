package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.CastMemberInfo;
import ro.uvt.info.storyboard.dto.TreeMapper;

import java.util.Comparator;
import java.util.List;

public class GetCastCommand implements Command<List<CastMemberInfo>> {

    private final Long filmId;

    public GetCastCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public List<CastMemberInfo> execute(CommandContext context) {
        return Lookup.film(context, filmId).getCastMembers().stream()
                .map(TreeMapper::toInfo)
                .sorted(Comparator.comparing(CastMemberInfo::id))
                .toList();
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
