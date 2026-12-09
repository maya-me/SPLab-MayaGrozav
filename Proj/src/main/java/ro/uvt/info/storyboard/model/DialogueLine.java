package ro.uvt.info.storyboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class DialogueLine extends ShotText {

    @Column(length = 2000)
    private String text;

    @ManyToOne
    @JoinColumn(name = "cast_member_id")
    private CastMember castMember;

    protected DialogueLine() {
    }

    public DialogueLine(String text) {
        this(text, null);
    }

    public DialogueLine(String text, CastMember castMember) {
        this.text = text;
        this.castMember = castMember;
    }

    @Override
    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public CastMember getCastMember() {
        return castMember;
    }

    @Override
    public String getLabel() {
        return castMember == null ? "Line: " + text : castMember.getName() + ": " + text;
    }

    @Override
    public void accept(StoryVisitor visitor) {
        visitor.visitDialogueLine(this);
    }
}
