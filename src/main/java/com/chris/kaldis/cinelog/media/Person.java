package com.chris.kaldis.cinelog.media;

import jakarta.persistence.*;
import lombok.*;

@NoArgsConstructor
@Getter
@Setter
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "person")
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @EqualsAndHashCode.Include
    @Column(nullable = false, unique = true)
    private String name;

    @Column(name = "tmdb_person_id", unique = true)
    private Integer tmdbPersonId;

    public Person(String name) {
        this.name = name;
    }

}
