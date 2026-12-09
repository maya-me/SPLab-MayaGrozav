package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.PropInfo;
import ro.uvt.info.storyboard.dto.TreeMapper;

import java.util.Comparator;
import java.util.List;

public class GetPropsCommand implements Command<List<PropInfo>> {

    private final Long filmId;

    public GetPropsCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public List<PropInfo> execute(CommandContext context) {
        return Lookup.film(context, filmId).getProps().stream()
                .map(TreeMapper::toInfo)
                .sorted(Comparator.comparing(PropInfo::id))
                .toList();
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
