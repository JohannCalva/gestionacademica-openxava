package com.unidevs.gestionacademica.model;

import java.util.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;
import org.openxava.calculators.*;

import com.unidevs.gestionacademica.validadores.*;

import lombok.*;

/**
 * Perfil de docente (RF 3.1). Tabla: docente (Fig. 5).
 */
@Entity
@Table(name = "docente")
@View(members =
    "identificacion [ cedula, activo ];" +
    "datosPersonales [ nombres, apellidos; correo; tituloAcademico ];" +
    "paralelos")
@Tab(properties = "cedula, apellidos, nombres, correo, tituloAcademico, activo",
     defaultOrder = "${apellidos} asc")
@Getter @Setter
public class Docente {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** RV-02. No se puede modificar una vez creado el perfil (RF 3.4). */
    @Required
    @ReadOnly(onCreate = false)
    @Column(length = 10, nullable = false, unique = true, updatable = false)
    String cedula;

    /** RV-04: letras (con tildes y ñ), espacios y guion; de 2 a 50 caracteres. */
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

    @Column(name = "titulo_academico", length = 80)
    String tituloAcademico;

    /** Se desactiva en lugar de eliminar (RF 3.5). */
    @Column(nullable = false)
    @DefaultValueCalculator(TrueCalculator.class)
    boolean activo;

    /** Paralelos que dicta (0..*). Solo consulta: se asignan desde el módulo Paralelo. */
    @OneToMany(mappedBy = "docente")
    @ReadOnly
    @ListProperties("periodo.nombre, asignatura.codigo, asignatura.nombre, codigo, cupo")
    Collection<Paralelo> paralelos;

    @AssertTrue(message = "Cédula no válida: deben ser 10 dígitos con provincia, tercer dígito y dígito verificador correctos")
    private boolean isCedulaValida() {
        return cedula == null || Cedula.esValida(cedula);
    }
}
