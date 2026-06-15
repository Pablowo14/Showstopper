package com.showstopper.api.domain.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "teams")
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(unique = true, nullable = false)
    private String name; // Ej: "T1"

    @Column(unique = true, nullable = false, length = 5)
    private String tag; // Ej: "SKT"

    @Column(name = "logo_url")
    private String logoUrl;

    @Column(name = "active")
    private Boolean active;

    // Relación: Un equipo tiene un Capitán (que es un Usuario)
    @OneToOne
    @JoinColumn(name = "captain_id", referencedColumnName = "id")
    private User captain;

    // Relación: Un equipo tiene muchos miembros
    // "mappedBy" significa que la clave ajena está en la clase TeamMember
    @OneToMany(mappedBy = "team", fetch = FetchType.LAZY)
    @Builder.Default
    @com.fasterxml.jackson.annotation.JsonManagedReference
    private Set<TeamMember> members = new HashSet<>();
}
