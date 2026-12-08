package ro.uvt.info.storyboard.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Scene implements StoryNode {

    @Id
    @GeneratedValue
    private Long id;

    private String title;

    @Column(length = 2000)
    private String description;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "scene_id")
    @OrderColumn(name = "position")
    private List<StoryElement> elements = new ArrayList<>();

    protected Scene() {
    }

    public Scene(String title, String description) {
        this.title = title;
        this.description = description;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<StoryElement> getElements() {
        return Collections.unmodifiableList(elements);
    }

    public void add(StoryElement element) {
        elements.add(element);
    }

    public boolean remove(StoryElement element) {
        return elements.remove(element);
    }

    @Override
    public String getLabel() {
        return "Scene: " + title;
    }

    @Override
    public List<? extends StoryNode> getChildren() {
        return getElements();
    }

    @Override
    public void accept(StoryVisitor visitor) {
        visitor.visitScene(this);
        for (StoryElement element : elements) {
            element.accept(visitor);
        }
    }
}
