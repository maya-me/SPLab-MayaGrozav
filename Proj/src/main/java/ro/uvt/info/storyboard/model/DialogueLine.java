package ro.uvt.info.storyboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class DialogueLine extends StoryElement {

    @Column(length = 2000)
    private String text;

    protected DialogueLine() {
    }

    public DialogueLine(String text) {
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
        return "Line: " + text;
    }
}
