package com.chris.kaldis.cinelog.media;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "media_item")
public class MediaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false, length = 31)
    private MediaType mediaType = MediaType.MOVIE;

    @Column(nullable = false)
    private String title;

    @Column(name = "runtime_minutes")
    private Integer runtimeMinutes;

    @Column(name = "release_year")
    private Integer releaseYear;

    @Column(name = "tmdb_id", unique = true)
    private Integer tmdbId;

    @Column(name = "poster_path")
    private String posterPath;

    @Column(nullable = false)
    private boolean wishlisted = false;

    // Set by the database (DEFAULT now()); Hibernate reads it back after insert.
    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false, insertable = false)
    private OffsetDateTime createdAt;

    @Setter(AccessLevel.NONE)
    @ManyToMany
    @JoinTable(
            name = "media_item_director",
            joinColumns = @JoinColumn(name = "media_item_id"),
            inverseJoinColumns = @JoinColumn(name = "person_id")
    )
    private Set<Person> directors = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "media_item_genre",
            joinColumns = @JoinColumn(name = "media_item_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id")
    )
    private Set<Genre> genres = new HashSet<>();

    @ToString.Exclude
    @OneToMany(mappedBy = "mediaItem", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<Viewing> viewings = new HashSet<>();

    public MediaItem(String title) {
        this.title = title;
    }

    // Keeps both sides in sync; Viewing.mediaItem is the owning side of the relationship.
    public void addViewing(Viewing viewing) {
        viewings.add(viewing);
        viewing.setMediaItem(this);
    }

    public String directorNames() {
    return directors.stream()
            .map(Person::getName)
            .sorted()
            .collect(Collectors.joining(", "));
    }

}
