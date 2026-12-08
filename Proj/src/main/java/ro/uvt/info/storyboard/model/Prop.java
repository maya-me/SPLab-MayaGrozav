package ro.uvt.info.storyboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import java.math.BigDecimal;

@Entity
public class Prop {

    @Id
    @GeneratedValue
    private Long id;

    private String title;

    @Column(length = 2000)
    private String details;

    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(name = "prop_type")
    private PropType type;

    protected Prop() {
    }

    public Prop(String title, String details, BigDecimal price, PropType type) {
        this.title = title;
        this.details = details;
        this.price = price;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDetails() {
        return details;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public PropType getType() {
        return type;
    }
}
