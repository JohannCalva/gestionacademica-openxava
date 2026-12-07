package com.unidevs.gestionacademica.model;

import java.util.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;
import org.openxava.calculators.*;

import lombok.*;

/**
 * Asignatura (materia) con código, horas y estado.
 * Tabla: asignatura (Fig. 5). Tiene 1..* componentes de evaluación.
 */
@Entity
@Table(name = "asignatura")
@View(members =
    "codigo, nombre;" +
    "horas, activa;" +
    "componentes")
@Getter @Setter
public class Asignatura {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Required
    @Column(length = 10, nullable = false, unique = true)
    String codigo;

    @Required
    @Column(length = 80, nullable = false)
    String nombre;

    @Min(1)
    @Column(length = 3, nullable = false)
    int horas;

    @Column(nullable = false)
    @DefaultValueCalculator(TrueCalculator.class)
    boolean activa;

    /**
     * Componentes de evaluación. La columna «ponderacion+» muestra el total
     * para comprobar a simple vista que suman 100 (la regla se valida en la fase 2).
     */
    @OneToMany(mappedBy = "asignatura", cascade = CascadeType.REMOVE)
    @ListProperties("nombre, ponderacion+")
    Collection<ComponenteEvaluacion> componentes;
}
