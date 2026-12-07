package com.unidevs.gestionacademica.model;

import java.util.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;

import lombok.*;

/**
 * Paralelo: grupo de una asignatura en un período, con docente y cupo (RF 4.1).
 * Tabla: paralelo (Fig. 5).
 * En el diagrama de clases, /matriculados y /cuposDisponibles son atributos
 * derivados: aquí son getters calculados (no se guardan).
 */
@Entity
@Table(name = "paralelo",
    uniqueConstraints = @UniqueConstraint(name = "uk_paralelo_periodo_asignatura_codigo",
        columnNames = { "periodo_id", "asignatura_id", "codigo" }))
@View(members =
    "periodo;" +
    "asignatura;" +
    "docente;" +
    "codigo, cupo;" +
    "ocupacion [ matriculados, cuposDisponibles ];" +
    "matriculas")
@Tab(properties = "periodo.nombre, asignatura.codigo, asignatura.nombre, codigo, docente.apellidos, docente.nombres, cupo",
     defaultOrder = "${periodo.nombre} desc, ${asignatura.codigo} asc, ${codigo} asc")
@Getter @Setter
public class Paralelo {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** CU-04: solo se ofrecen períodos abiertos. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "periodo_id", nullable = false)
    @DescriptionsList(descriptionProperties = "nombre", condition = "${estado} = 'ABIERTO'")
    PeriodoLectivo periodo;

    /** Solo asignaturas activas. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asignatura_id", nullable = false)
    @DescriptionsList(descriptionProperties = "codigo, nombre", condition = "${activa} = true")
    Asignatura asignatura;

    /** RF 3.5: un docente desactivado no recibe nuevas asignaciones. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "docente_id", nullable = false)
    @DescriptionsList(descriptionProperties = "cedula, apellidos, nombres", condition = "${activo} = true")
    Docente docente;

    /** RV-05: alfanumérico en mayúsculas, de 3 a 10 caracteres, sin espacios. */
    @Required
    @Pattern(regexp = "[A-Z0-9]{3,10}", message = "El código debe tener de 3 a 10 letras mayúsculas o números, sin espacios")
    @Column(length = 10, nullable = false)
    String codigo;

    /** RF 4.1: entero de 1 a 100. */
    @Min(1) @Max(100)
    @Column(length = 3, nullable = false)
    int cupo;

    /** Matrículas del paralelo. Solo consulta: se matricula desde el módulo Matrícula. */
    @OneToMany(mappedBy = "paralelo")
    @ReadOnly
    @ListProperties("estudiante.cedula, estudiante.apellidos, estudiante.nombres, estado, fechaHora")
    Collection<Matricula> matriculas;

    /** /matriculados: matrículas ACTIVA del paralelo. */
    public int getMatriculados() {
        if (matriculas == null) return 0;
        return (int) matriculas.stream().filter(m -> m.getEstado() == EstadoMatricula.ACTIVA).count();
    }

    /** /cuposDisponibles = cupo − matriculados. */
    @Depends("cupo")
    public int getCuposDisponibles() {
        return cupo - getMatriculados();
    }

    /**
     * CU-04: los paralelos se crean y modifican solo en períodos abiertos.
     * Refuerza el filtro del combo (por si se elige un período que luego se cerró).
     */
    @AssertTrue(message = "Solo se pueden registrar o modificar paralelos de un período lectivo ABIERTO")
    private boolean isPeriodoAbierto() {
        return periodo == null || periodo.getEstado() != EstadoPeriodo.CERRADO;
    }
}
