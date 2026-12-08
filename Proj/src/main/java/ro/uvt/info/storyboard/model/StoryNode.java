package ro.uvt.info.storyboard.model;

import java.util.List;

public interface StoryNode {

    String getLabel();

    List<? extends StoryNode> getChildren();

    void accept(StoryVisitor visitor);
}
