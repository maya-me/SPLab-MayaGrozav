package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.StoryboardView;
import ro.uvt.info.storyboard.visitors.StoryboardVisitor;

public class GetStoryboardCommand implements Command<StoryboardView> {

    private final Long filmId;

    public GetStoryboardCommand(Long filmId) {
        this.filmId = filmId;
    }

    @Override
    public StoryboardView execute(CommandContext context) {
        StoryboardVisitor visitor = new StoryboardVisitor();
        Lookup.film(context, filmId).accept(visitor);
        return visitor.getResult();
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
