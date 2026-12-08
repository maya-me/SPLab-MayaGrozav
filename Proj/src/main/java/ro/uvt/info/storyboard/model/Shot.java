package ro.uvt.info.storyboard.model;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;

import java.util.List;

@Entity
public class Shot extends StoryElement {

    private String title;
    private int durationSec;

    @Embedded
    private Sketch sketch;

    protected Shot() {
    }

    public Shot(String title, int durationSec) {
        this.title = title;
        this.durationSec = durationSec;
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

    @Override
    public String getLabel() {
        return "Shot: " + title + " (" + durationSec + "s)";
    }

    public Sketch getSketch() {
        return sketch;
    }

    public void setSketch(Sketch sketch) {
        this.sketch = sketch;
    }

    @Override
    public List<? extends StoryNode> getChildren() {
        return sketch == null ? List.of() : List.of(sketch);
    }
}
