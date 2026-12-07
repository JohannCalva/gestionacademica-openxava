package com.unidevs.gestionacademica.model;

import java.time.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;
import org.openxava.calculators.*;

import lombok.*;

/**
 * Período lectivo: fechas, límite de notas, umbral de asistencia y estado.
 * Tabla: periodo_lectivo (Fig. 5). Relaciones con Paralelo y Bitacora se
 * añaden en los bloques C y E.
 */
@Entity
@Table(name = "periodo_lectivo")
@View(members =
    "nombre, estado;" +
    "fechas [ fechaInicio, fechaFin; fechaLimiteNotas ];" +
    "umbralAsistencia")
@Getter @Setter
public class PeriodoLectivo {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Required
    @Column(length = 40, nullable = false, unique = true)
    String nombre;

    @Required
    @Column(name = "fecha_inicio", nullable = false)
    LocalDate fechaInicio;

    @Required
    @Column(name = "fecha_fin", nullable = false)
    LocalDate fechaFin;

    @Required
    @Column(name = "fecha_limite_notas", nullable = false)
    LocalDate fechaLimiteNotas;

    /** Porcentaje mínimo de asistencia; 70 % por defecto (RF 6.5). */
    @Min(0) @Max(100)
    @Column(name = "umbral_asistencia", length = 3, nullable = false)
    @DefaultValueCalculator(value = IntegerCalculator.class,
        properties = @PropertyValue(name = "value", value = "70"))
    int umbralAsistencia;

    /** Todo período inicia «Abierto» (RF 2.1); solo se cierra con la acción de cierre (iteración 3). */
    @ReadOnly
    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    @DefaultValueCalculator(value = EnumCalculator.class, properties = {
        @PropertyValue(name = "enumType", value = "com.unidevs.gestionacademica.model.EstadoPeriodo"),
        @PropertyValue(name = "value", value = "ABIERTO")
    })
    EstadoPeriodo estado;

    @PrePersist
    void alCrear() {
        if (estado == null) estado = EstadoPeriodo.ABIERTO;
    }

    /** RV-06: las fechas deben ser coherentes. */
    @AssertTrue(message = "La fecha de fin debe ser posterior a la de inicio y la fecha límite de notas debe estar dentro del período")
    private boolean isFechasCoherentes() {
        if (fechaInicio == null || fechaFin == null || fechaLimiteNotas == null) return true;
        return fechaFin.isAfter(fechaInicio)
            && !fechaLimiteNotas.isBefore(fechaInicio)
            && !fechaLimiteNotas.isAfter(fechaFin);
    }
}
