package com.chris.kaldis.cinelog.media;

import jakarta.persistence.*;
import lombok.*;

import java.util.Set;
import java.util.stream.Collectors;

@NoArgsConstructor
@Getter
@Setter
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "genre")
public class Genre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @EqualsAndHashCode.Include
    @Column(nullable = false, unique = true, length = 63)
    private String name;

    public Genre(String name) {
        this.name = name;
    }

    /** Sorted, comma-separated names for display in forms and grids. */
    public static String displayNames(Set<Genre> genres) {
        return genres.stream().map(Genre::getName).sorted().collect(Collectors.joining(", "));
    }

}
