package ru.leti.boardgames.entity;

import ru.leti.boardgames.validation.DomainValues;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "publishers")
public class Publisher {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, columnDefinition = "text")
    private String name;

    protected Publisher() {
    }

    public Publisher(String name) {
        setName(name);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = DomainValues.requiredText(name, "name");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof Publisher publisher
                && getId() != null && getId().equals(publisher.getId());
    }

    @Override
    public int hashCode() {
        return Publisher.class.hashCode();
    }
}
