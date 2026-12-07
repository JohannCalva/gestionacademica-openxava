package com.unidevs.gestionacademica.model;

import java.util.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;
import org.openxava.calculators.*;

import com.unidevs.gestionacademica.validadores.*;

import lombok.*;

/**
 * Perfil de estudiante (RF 3.2). Tabla: estudiante (Fig. 5).
 * Sigue 1 Malla.
 */
@Entity
@Table(name = "estudiante")
@View(members =
    "identificacion [ cedula, activo ];" +
    "datosPersonales [ nombres, apellidos; correo ];" +
    "malla;" +
    "matriculas")
@Tab(properties = "cedula, apellidos, nombres, correo, malla.nombre, activo",
     defaultOrder = "${apellidos} asc")
@Getter @Setter
public class Estudiante {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** RV-02. No se puede modificar una vez creado el perfil (RF 3.4). */
    @Required
    @ReadOnly(onCreate = false)
    @Column(length = 10, nullable = false, unique = true, updatable = false)
    String cedula;

    /** RV-04. */
    @Required
    @Pattern(regexp = "[\\p{L} -]{2,50}", message = "Los nombres solo admiten letras, espacios y guion (2 a 50 caracteres)")
    @Column(length = 50, nullable = false)
    String nombres;

    @Required
    @Pattern(regexp = "[\\p{L} -]{2,50}", message = "Los apellidos solo admiten letras, espacios y guion (2 a 50 caracteres)")
    @Column(length = 50, nullable = false)
    String apellidos;

    /** RV-03. */
    @Required
    @Email
    @Column(length = 100, nullable = false, unique = true)
    String correo;

    /** Se desactiva en lugar de eliminar (RF 3.5). */
    @Column(nullable = false)
    @DefaultValueCalculator(TrueCalculator.class)
    boolean activo;

    /** Malla obligatoria (1 en el diagrama de clases). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "malla_id", nullable = false)
    @DescriptionsList(descriptionProperties = "nombre")
    Malla malla;

    /** Matrículas del estudiante (RF 5.6). Solo consulta: se crean desde el módulo Matrícula. */
    @OneToMany(mappedBy = "estudiante")
    @ReadOnly
    @ListProperties("periodo.nombre, asignatura.codigo, asignatura.nombre, paralelo.codigo, estado")
    Collection<Matricula> matriculas;

    @AssertTrue(message = "Cédula no válida: deben ser 10 dígitos con provincia, tercer dígito y dígito verificador correctos")
    private boolean isCedulaValida() {
        return cedula == null || Cedula.esValida(cedula);
    }

    /** RF 3.2 / RF 2.4: no se puede asignar una malla sin asignaturas. */
    @AssertTrue(message = "La malla seleccionada no tiene asignaturas")
    private boolean isMallaConAsignaturas() {
        return malla == null || (malla.getAsignaturas() != null && !malla.getAsignaturas().isEmpty());
    }
}
