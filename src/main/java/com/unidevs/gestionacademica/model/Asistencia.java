package com.unidevs.gestionacademica.model;

import java.time.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;
import org.openxava.calculators.*;

import lombok.*;

/**
 * Asistencia de un estudiante (matrícula) en una fecha de clase (CU-06).
 * Tabla: asistencia (Fig. 5).
 */
@Entity
@Table(name = "asistencia",
    uniqueConstraints = @UniqueConstraint(name = "uk_asistencia_matricula_fecha",
        columnNames = { "matricula_id", "fecha" }))
@View(members = "matricula; fecha, estado")
@Tab(properties = "fecha, matricula.periodo.nombre, matricula.asignatura.codigo, matricula.paralelo.codigo, " +
                  "matricula.estudiante.apellidos, matricula.estudiante.nombres, estado",
     defaultOrder = "${fecha} desc")
@Getter @Setter
public class Asistencia {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    @DescriptionsList(descriptionProperties = "estudiante.apellidos, estudiante.nombres, asignatura.codigo, paralelo.codigo",
                      condition = "${estado} = 'ACTIVA'")
    Matricula matricula;

    /** RF 6.1 / RV-06: fecha de clase no futura. */
    @Required
    @PastOrPresent(message = "La fecha de clase no puede ser futura")
    @Column(nullable = false)
    @DefaultValueCalculator(CurrentLocalDateCalculator.class)
    LocalDate fecha;

    /** RF 6.1: presente, ausente o justificado. */
    @Required
    @Enumerated(EnumType.STRING)
    @Column(length = 12, nullable = false)
    @DefaultValueCalculator(value = EnumCalculator.class, properties = {
        @PropertyValue(name = "enumType", value = "com.unidevs.gestionacademica.model.EstadoAsistencia"),
        @PropertyValue(name = "value", value = "PRESENTE")
    })
    EstadoAsistencia estado;

    /** RF 6.1: la fecha de clase debe estar dentro del período del paralelo. */
    @AssertTrue(message = "La fecha de clase debe estar dentro de las fechas del período lectivo")
    private boolean isFechaDentroDelPeriodo() {
        if (fecha == null || matricula == null) return true;
        PeriodoLectivo periodo = matricula.getParalelo().getPeriodo();
        return !fecha.isBefore(periodo.getFechaInicio()) && !fecha.isAfter(periodo.getFechaFin());
    }

    /** RF 6.3: la asistencia se registra y corrige solo mientras el período esté abierto. */
    @AssertTrue(message = "Solo se puede registrar o corregir asistencia en un período lectivo ABIERTO")
    private boolean isPeriodoAbierto() {
        return matricula == null || matricula.getParalelo().getPeriodo().getEstado() != EstadoPeriodo.CERRADO;
    }
}
