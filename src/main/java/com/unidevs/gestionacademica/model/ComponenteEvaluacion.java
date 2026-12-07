package com.unidevs.gestionacademica.model;

import java.math.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;

import lombok.*;

/**
 * Componente de evaluación de una asignatura con su ponderación (%).
 * Tabla: componente_evaluacion (Fig. 5).
 */
@Entity
@Table(name = "componente_evaluacion")
@View(members = "asignatura; nombre, ponderacion")
@Getter @Setter
public class ComponenteEvaluacion {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asignatura_id", nullable = false)
    @DescriptionsList(descriptionProperties = "codigo, nombre")
    Asignatura asignatura;

    @Required
    @Column(length = 80, nullable = false)
    String nombre;

    /** DECIMAL(5,2): de 0.01 a 100.00. */
    @Required
    @DecimalMin("0.01") @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(precision = 5, scale = 2, nullable = false)
    BigDecimal ponderacion;
}
