package ro.uvt.info.storyboard.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;

import java.util.List;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class ShotText implements StoryNode {

    @Id
    @GeneratedValue
    private Long id;

    public Long getId() {
        return id;
    }

    public abstract String getText();

    @Override
    public List<? extends StoryNode> getChildren() {
        return List.of();
    }
}
