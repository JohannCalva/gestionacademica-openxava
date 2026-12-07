package com.unidevs.gestionacademica.model;

import java.math.*;
import java.time.*;
import java.util.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;
import org.openxava.calculators.*;

import lombok.*;

/**
 * Matrícula de un estudiante en un paralelo (CU-05). Tabla: matricula (Fig. 5).
 *
 * El ER añade asignatura_id y periodo_id, que no están en el diagrama de clases:
 * es una desnormalización para la única (estudiante, asignatura, período) de
 * RF 5.3. Aquí se copian del paralelo en @PrePersist/@PreUpdate y no se muestran
 * en el formulario, para que no se puedan contradecir con el paralelo.
 */
@Entity
@Table(name = "matricula",
    uniqueConstraints = @UniqueConstraint(name = "uk_matricula_estudiante_asignatura_periodo",
        columnNames = { "estudiante_id", "asignatura_id", "periodo_id" }))
@View(members =
    "datos [ estudiante; paralelo; estado, fechaHora ];" +
    "resultados [ promedio, porcentajeAsistencia ];" +
    "calificaciones;" +
    "asistencias")
@Tab(properties = "periodo.nombre, estudiante.cedula, estudiante.apellidos, estudiante.nombres, " +
                  "asignatura.codigo, asignatura.nombre, paralelo.codigo, estado, fechaHora",
     defaultOrder = "${fechaHora} desc")
@Getter @Setter
public class Matricula {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** RF 5.1: solo estudiantes activos. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id", nullable = false)
    @DescriptionsList(descriptionProperties = "cedula, apellidos, nombres", condition = "${activo} = true")
    Estudiante estudiante;

    /** RF 5.1: paralelos de un período abierto. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paralelo_id", nullable = false)
    @DescriptionsList(descriptionProperties = "periodo.nombre, asignatura.codigo, asignatura.nombre, codigo",
                      condition = "${periodo.estado} = 'ABIERTO'")
    Paralelo paralelo;

    /**
     * Copia de paralelo.asignatura (ER). Sin optional=false a propósito: OpenXava
     * trataría la referencia como obligatoria en el formulario antes de que
     * @PrePersist la rellene. La BD sí la exige (nullable=false).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignatura_id", nullable = false)
    Asignatura asignatura;

    /** Copia de paralelo.periodo (ER). Mismo criterio que asignatura. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "periodo_id", nullable = false)
    PeriodoLectivo periodo;

    /** RF 5.5: fecha y hora de la matrícula; la fija el sistema. */
    @ReadOnly
    @Column(name = "fecha_hora", nullable = false)
    LocalDateTime fechaHora;

    /** No se elimina: se desactiva (RNF de seguridad). */
    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    @DefaultValueCalculator(value = EnumCalculator.class, properties = {
        @PropertyValue(name = "enumType", value = "com.unidevs.gestionacademica.model.EstadoMatricula"),
        @PropertyValue(name = "value", value = "ACTIVA")
    })
    EstadoMatricula estado;

    @OneToMany(mappedBy = "matricula")
    @ListProperties("componente.nombre, componente.ponderacion, valor")
    Collection<Calificacion> calificaciones;

    @OneToMany(mappedBy = "matricula")
    @ListProperties("fecha, estado")
    Collection<Asistencia> asistencias;

    @PrePersist
    void alCrear() {
        fechaHora = LocalDateTime.now();
        if (estado == null) estado = EstadoMatricula.ACTIVA;
        copiarDelParalelo();
    }

    @PreUpdate
    void alModificar() {
        copiarDelParalelo();
    }

    /** Mantiene la desnormalización del ER coherente con el paralelo. */
    private void copiarDelParalelo() {
        if (paralelo != null) {
            asignatura = paralelo.getAsignatura();
            periodo = paralelo.getPeriodo();
        }
    }

    /**
     * RF 7.3 / RV-07: promedio ponderado Σ(nota × ponderación ÷ 100), redondeado
     * a 2 decimales (HALF_UP). Si falta alguna nota de los componentes de la
     * asignatura devuelve null («Incompleto»): no se calcula parcial y una nota
     * vacía no equivale a 0 (RF 7.1).
     * En el diagrama de clases es la operación promedio().
     */
    public BigDecimal getPromedio() {
        if (paralelo == null) return null;
        Collection<ComponenteEvaluacion> componentes = paralelo.getAsignatura().getComponentes();
        if (componentes == null || componentes.isEmpty()) return null;
        BigDecimal suma = BigDecimal.ZERO;
        for (ComponenteEvaluacion componente : componentes) {
            BigDecimal valor = notaDe(componente);
            if (valor == null) return null;
            suma = suma.add(valor.multiply(componente.getPonderacion()));
        }
        return suma.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal notaDe(ComponenteEvaluacion componente) {
        if (calificaciones == null) return null;
        for (Calificacion calificacion : calificaciones) {
            if (calificacion.getComponente() != null
                    && Objects.equals(calificacion.getComponente().getId(), componente.getId())) {
                return calificacion.getValor();
            }
        }
        return null;
    }

    /**
     * RF 6.4: (presentes + justificados) ÷ clases registradas × 100, con 2
     * decimales. Sin registros devuelve null («Sin registros», no 0 %).
     * En el diagrama de clases es la operación porcentajeAsist().
     */
    public BigDecimal getPorcentajeAsistencia() {
        if (asistencias == null || asistencias.isEmpty()) return null;
        long asistidas = asistencias.stream()
            .filter(a -> a.getEstado() == EstadoAsistencia.PRESENTE || a.getEstado() == EstadoAsistencia.JUSTIFICADO)
            .count();
        return BigDecimal.valueOf(asistidas * 100)
            .divide(BigDecimal.valueOf(asistencias.size()), 2, RoundingMode.HALF_UP);
    }

    /** RF 5.1 / RF 3.5: solo se matricula a estudiantes activos (no afecta a matrículas ya existentes). */
    @AssertTrue(message = "El estudiante está desactivado y no se le pueden registrar nuevas matrículas")
    private boolean isEstudianteActivo() {
        return id != null || estudiante == null || estudiante.isActivo();
    }

    /** RF 5.1: la asignatura del paralelo debe pertenecer a la malla del estudiante. */
    @AssertTrue(message = "La asignatura del paralelo no pertenece a la malla curricular del estudiante")
    private boolean isAsignaturaEnMalla() {
        if (estudiante == null || paralelo == null || estudiante.getMalla() == null) return true;
        Long idAsignatura = paralelo.getAsignatura().getId();
        Set<Asignatura> asignaturas = estudiante.getMalla().getAsignaturas();
        return asignaturas != null && asignaturas.stream().anyMatch(a -> Objects.equals(a.getId(), idAsignatura));
    }

    /** RF 5.1: solo en paralelos de un período abierto. */
    @AssertTrue(message = "Solo se puede matricular en paralelos de un período lectivo ABIERTO")
    private boolean isPeriodoAbierto() {
        return paralelo == null || paralelo.getPeriodo().getEstado() != EstadoPeriodo.CERRADO;
    }
}
