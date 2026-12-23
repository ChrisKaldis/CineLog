package com.chris.kaldis.cinelog.media;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "viewing")
public class Viewing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "media_item_id", nullable = false)
    private MediaItem mediaItem;

    @Column(name = "watched_on", nullable = false)
    private LocalDate watchedOn;

    @Column(name = "in_cinema")
    private boolean inCinema = false;

    @Column(name = "comments")
    private String comments;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false, insertable = false)
    private OffsetDateTime createdAt;

    public Viewing(LocalDate watchedOn, boolean inCinema, String comments) {
        this.watchedOn = watchedOn;
        this.inCinema = inCinema;
        this.comments = comments;
    }

    // Equality uses the database ID once the entity is saved.
    // Before that, an object only equals itself.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Viewing other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
