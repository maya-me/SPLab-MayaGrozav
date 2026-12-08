package ro.uvt.info.storyboard.model;

import jakarta.persistence.Entity;

@Entity
public class Shot extends StoryElement {

    private String title;
    private int durationSec;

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
}
