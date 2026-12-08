package ro.uvt.info.storyboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class StageDirection extends StoryElement {

    @Column(length = 2000)
    private String text;

    protected StageDirection() {
    }

    public StageDirection(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    @Override
    public String getLabel() {
        return "Direction: " + text;
    }

    @Override
    public void accept(StoryVisitor visitor) {
        visitor.visitStageDirection(this);
    }
}
