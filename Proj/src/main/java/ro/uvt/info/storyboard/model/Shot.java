package ro.uvt.info.storyboard.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Shot implements StoryNode {

    @Id
    @GeneratedValue
    private Long id;

    private String title;
    private int durationSec;

    @Embedded
    private Sketch sketch;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "shot_id")
    @OrderColumn(name = "position")
    private List<ShotText> texts = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "shot_id")
    @OrderBy("id")
    private List<Marker> markers = new ArrayList<>();

    protected Shot() {
    }

    public Shot(String title, int durationSec) {
        this.title = title;
        this.durationSec = durationSec;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(int durationSec) {
        this.durationSec = durationSec;
    }

    public Sketch getSketch() {
        return sketch;
    }

    public void setSketch(Sketch sketch) {
        this.sketch = sketch;
    }

    public List<ShotText> getTexts() {
        return Collections.unmodifiableList(texts);
    }

    public void addText(ShotText text) {
        texts.add(text);
    }

    public boolean removeText(ShotText text) {
        return texts.remove(text);
    }

    public List<Marker> getMarkers() {
        return Collections.unmodifiableList(markers);
    }

    public void addMarker(Marker marker) {
        markers.add(marker);
    }

    public boolean removeMarker(Marker marker) {
        return markers.remove(marker);
    }

    @Override
    public String getLabel() {
        return "Shot: " + title + " (" + durationSec + "s)";
    }

    @Override
    public List<? extends StoryNode> getChildren() {
        List<StoryNode> children = new ArrayList<>(texts);
        if (sketch != null) {
            children.add(sketch);
        }
        children.addAll(markers);
        return children;
    }

    @Override
    public void accept(StoryVisitor visitor) {
        visitor.visitShot(this);
        for (ShotText text : texts) {
            text.accept(visitor);
        }
        if (sketch != null) {
            sketch.accept(visitor);
        }
        for (Marker marker : markers) {
            marker.accept(visitor);
        }
    }
}
