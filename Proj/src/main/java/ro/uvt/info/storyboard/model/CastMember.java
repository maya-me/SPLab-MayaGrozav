package ro.uvt.info.storyboard.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class CastMember {

    @Id
    @GeneratedValue
    private Long id;

    private String name;

    protected CastMember() {
    }

    public CastMember(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
