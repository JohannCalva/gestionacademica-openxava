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

    /** RV-05: alfanumérico en mayúsculas, de 3 a 10 caracteres, sin espacios. */
    @Required
    @Pattern(regexp = "[A-Z0-9]{3,10}", message = "El código debe tener de 3 a 10 letras mayúsculas o números, sin espacios")
    @Column(length = 10, nullable = false, unique = true)
    String codigo;

    @Required
    @Size(min = 3, max = 80)
    @Column(length = 80, nullable = false)
    String nombre;

    /** RF 2.3: entero de 1 a 300. */
    @Min(1) @Max(300)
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
