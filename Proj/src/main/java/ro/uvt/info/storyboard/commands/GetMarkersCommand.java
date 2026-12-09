package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.MarkerView;
import ro.uvt.info.storyboard.dto.TreeMapper;

import java.util.List;

public class GetMarkersCommand implements Command<List<MarkerView>> {

    private final Long shotId;

    public GetMarkersCommand(Long shotId) {
        this.shotId = shotId;
    }

    @Override
    public List<MarkerView> execute(CommandContext context) {
        return Lookup.shot(context, shotId).getMarkers().stream().map(TreeMapper::toView).toList();
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
