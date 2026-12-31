package ro.uvt.info.storyboard.commands;

import org.springframework.data.domain.Sort;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.TreeMapper;

import java.util.List;

public class GetAllFilmsCommand implements Command<List<FilmInfo>> {

    @Override
    public List<FilmInfo> execute(CommandContext context) {
        return context.films().findAll(Sort.by("id")).stream().map(TreeMapper::toInfo).toList();
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
