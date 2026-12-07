package com.unidevs.gestionacademica.model;

import java.util.*;

import jakarta.persistence.*;

import org.openxava.annotations.*;

import lombok.*;

/**
 * Malla: conjunto de asignaturas que cursa un estudiante.
 * Tabla: malla + tabla de unión malla_asignatura (M:N, Fig. 5).
 */
@Entity
@Table(name = "malla")
@View(members = "nombre; asignaturas; estudiantes")
@Getter @Setter
public class Malla {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Required
    @Column(length = 100, nullable = false, unique = true)
    String nombre;

    /**
     * Se usa Set (no List/Collection) para que Hibernate genere la PK compuesta
     * (malla_id, asignatura_id) en la tabla de unión, como pide el diagrama ER,
     * y una asignatura no se repita dentro de la misma malla.
     */
    @ManyToMany
    @JoinTable(name = "malla_asignatura",
        joinColumns = @JoinColumn(name = "malla_id"),
        inverseJoinColumns = @JoinColumn(name = "asignatura_id"))
    @ListProperties("codigo, nombre, horas, activa")
    Set<Asignatura> asignaturas;

    /** Estudiantes que siguen esta malla (0..*). Solo consulta: la malla se asigna desde el estudiante. */
    @OneToMany(mappedBy = "malla")
    @ReadOnly
    @ListProperties("cedula, apellidos, nombres, activo")
    Collection<Estudiante> estudiantes;
}
