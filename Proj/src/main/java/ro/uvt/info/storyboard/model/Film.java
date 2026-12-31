package ro.uvt.info.storyboard.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Film implements StoryNode {

    @Id
    @GeneratedValue
    private Long id;

    private String title;

    @Column(length = 2000)
    private String description;

    @Column(precision = 12, scale = 2)
    private BigDecimal budgetCap;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "film_id")
    @OrderColumn(name = "position")
    private List<Scene> scenes = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "film_id")
    @OrderBy("id")
    private List<Prop> props = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "film_id")
    @OrderBy("id")
    private List<CastMember> castMembers = new ArrayList<>();

    protected Film() {
    }

    public Film(String title, String description, BigDecimal budgetCap) {
        this.title = title;
        this.description = description;
        this.budgetCap = budgetCap;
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

    public BigDecimal getBudgetCap() {
        return budgetCap;
    }

    public void setBudgetCap(BigDecimal budgetCap) {
        this.budgetCap = budgetCap;
    }

    public List<Scene> getScenes() {
        return Collections.unmodifiableList(scenes);
    }

    public void add(Scene scene) {
        scenes.add(scene);
    }

    public boolean remove(Scene scene) {
        return scenes.remove(scene);
    }

    public void clearScenes() {
        scenes.clear();
    }

    public List<Prop> getProps() {
        return Collections.unmodifiableList(props);
    }

    public void addProp(Prop prop) {
        props.add(prop);
    }

    public boolean removeProp(Prop prop) {
        return props.remove(prop);
    }

    public List<CastMember> getCastMembers() {
        return Collections.unmodifiableList(castMembers);
    }

    public void addCastMember(CastMember castMember) {
        castMembers.add(castMember);
    }

    public boolean removeCastMember(CastMember castMember) {
        return castMembers.remove(castMember);
    }

    @Override
    public String getLabel() {
        return "Film: " + title;
    }

    @Override
    public List<? extends StoryNode> getChildren() {
        return getScenes();
    }

    @Override
    public void accept(StoryVisitor visitor) {
        visitor.visitFilm(this);
        for (Scene scene : scenes) {
            scene.accept(visitor);
        }
    }
}
