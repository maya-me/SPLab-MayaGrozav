package ro.uvt.info.storyboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.util.List;

@Entity
public class Marker implements StoryNode {

    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "cell_x")
    private int x;

    @Column(name = "cell_y")
    private int y;

    @ManyToOne
    @JoinColumn(name = "prop_id")
    private Prop prop;

    @ManyToOne
    @JoinColumn(name = "cast_member_id")
    private CastMember castMember;

    protected Marker() {
    }

    public Marker(int x, int y, Prop prop, CastMember castMember) {
        this.x = x;
        this.y = y;
        this.prop = prop;
        this.castMember = castMember;
    }

    public Long getId() {
        return id;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Prop getProp() {
        return prop;
    }

    public CastMember getCastMember() {
        return castMember;
    }

    @Override
    public String getLabel() {
        String target = prop != null ? prop.getTitle() : castMember.getName();
        return "Marker: " + target + " at (" + x + ", " + y + ")";
    }

    @Override
    public List<? extends StoryNode> getChildren() {
        return List.of();
    }

    @Override
    public void accept(StoryVisitor visitor) {
        visitor.visitMarker(this);
    }
}
