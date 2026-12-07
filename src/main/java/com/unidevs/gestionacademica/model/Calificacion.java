package com.unidevs.gestionacademica.model;

import java.math.*;
import java.util.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;

import lombok.*;

/**
 * Nota de una matrícula en un componente de evaluación (CU-07).
 * Tabla: calificacion (Fig. 5). En el diagrama de clases el tipo del
 * componente aparece como «CompEvaluacion».
 *
 * El ER añade asignatura_id (no está en el diagrama de clases); se copia del
 * componente en @PrePersist/@PreUpdate y no se muestra en el formulario.
 */
@Entity
@Table(name = "calificacion",
    uniqueConstraints = @UniqueConstraint(name = "uk_calificacion_matricula_componente",
        columnNames = { "matricula_id", "componente_id" }))
@View(members = "matricula; componente; valor")
@Tab(properties = "matricula.periodo.nombre, asignatura.codigo, matricula.paralelo.codigo, " +
                  "matricula.estudiante.apellidos, matricula.estudiante.nombres, componente.nombre, componente.ponderacion, valor",
     defaultOrder = "${asignatura.codigo} asc, ${matricula.estudiante.apellidos} asc")
@Getter @Setter
public class Calificacion {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    @DescriptionsList(descriptionProperties = "estudiante.apellidos, estudiante.nombres, asignatura.codigo, paralelo.codigo",
                      condition = "${estado} = 'ACTIVA'")
    Matricula matricula;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "componente_id", nullable = false)
    @DescriptionsList(descriptionProperties = "asignatura.codigo, nombre, ponderacion")
    ComponenteEvaluacion componente;

    /** Copia de componente.asignatura (ER). Sin optional=false por el mismo motivo que en Matricula. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignatura_id", nullable = false)
    Asignatura asignatura;

    /** RF 7.1 / RV-07: de 0.00 a 10.00 con máximo 2 decimales; vacía = «sin nota» (no es 0). */
    @DecimalMin(value = "0.00", message = "La nota no puede ser negativa")
    @DecimalMax(value = "10.00", message = "La nota no puede ser mayor que 10.00")
    @Digits(integer = 2, fraction = 2, message = "La nota admite como máximo 2 decimales")
    @Column(precision = 4, scale = 2)
    BigDecimal valor;

    @PrePersist @PreUpdate
    void copiarAsignatura() {
        if (componente != null) asignatura = componente.getAsignatura();
    }

    /** El componente debe ser de la asignatura del paralelo en que está matriculado el estudiante. */
    @AssertTrue(message = "El componente de evaluación no pertenece a la asignatura de la matrícula")
    private boolean isComponenteDeLaAsignatura() {
        if (matricula == null || componente == null) return true;
        return Objects.equals(componente.getAsignatura().getId(), matricula.getParalelo().getAsignatura().getId());
    }

    /** RF 7.2 / RF 7.5: con el período cerrado nadie puede modificar notas. */
    @AssertTrue(message = "No se pueden registrar ni modificar notas de un período lectivo CERRADO")
    private boolean isPeriodoAbierto() {
        return matricula == null || matricula.getParalelo().getPeriodo().getEstado() != EstadoPeriodo.CERRADO;
    }
}
