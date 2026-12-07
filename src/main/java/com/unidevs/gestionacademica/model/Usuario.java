package com.unidevs.gestionacademica.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;
import org.openxava.calculators.*;

import lombok.*;

/**
 * Cuenta de acceso con rol (RF 1.3, RF 1.4). Tabla: usuario (Fig. 5).
 *
 * La contraseña se escribe en el campo transitorio «clave» (no se guarda) y
 * solo se almacena su hash en hash_clave, para cumplir el RNF de seguridad
 * («nunca en texto plano»). En esta fase se usa SHA-256; en la fase de
 * seguridad se recomienda BCrypt (hash con sal).
 *
 * Nota: el inicio de sesión real de esta fase sigue siendo el de OpenXava
 * (admin/admin); esta entidad modela las cuentas del dominio.
 */
@Entity
@Table(name = "usuario")
@View(members =
    "cuenta [ nombreUsuario, activo; rol; clave ];" +
    "perfil [ docente; estudiante ]")
@Tab(properties = "nombreUsuario, rol, docente.apellidos, estudiante.apellidos, activo",
     defaultOrder = "${nombreUsuario} asc")
@Getter @Setter
public class Usuario {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** RF 1.3: de 3 a 30 caracteres alfanuméricos, único. */
    @Required
    @Pattern(regexp = "[A-Za-z0-9]{3,30}", message = "El nombre de usuario debe tener de 3 a 30 letras o números")
    @Column(name = "nombre_usuario", length = 30, nullable = false, unique = true)
    String nombreUsuario;

    /** Solo se guarda el hash. No se muestra en pantalla. */
    @Hidden
    @Column(name = "hash_clave", length = 255, nullable = false)
    String hashClave;

    /**
     * Contraseña en claro: solo se usa para calcular el hash, no se guarda.
     * RV-08 se valida en isClaveSegura() y no con @Pattern, porque al editar
     * una cuenta sin cambiar la contraseña el campo llega vacío ("").
     */
    @Transient
    @Password
    String clave;

    @Required
    @Enumerated(EnumType.STRING)
    @Column(length = 15, nullable = false)
    Rol rol;

    /** Un usuario inactivo no podrá ingresar (RF 1.4). */
    @Column(nullable = false)
    @DefaultValueCalculator(TrueCalculator.class)
    boolean activo;

    /** Perfil de docente (0..1, solo si el rol es DOCENTE). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "docente_id")
    @DescriptionsList(descriptionProperties = "cedula, apellidos, nombres")
    Docente docente;

    /** Perfil de estudiante (0..1, solo si el rol es ESTUDIANTE). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estudiante_id")
    @DescriptionsList(descriptionProperties = "cedula, apellidos, nombres")
    Estudiante estudiante;

    /** Al escribir una contraseña se calcula y guarda su hash. */
    public void setClave(String clave) {
        this.clave = clave;
        if (clave != null && !clave.isBlank()) {
            this.hashClave = sha256(clave);
        }
    }

    /** Al crear la cuenta la contraseña es obligatoria (RV-01). */
    @AssertTrue(message = "Debe ingresar una contraseña")
    private boolean isClaveDefinida() {
        return hashClave != null;
    }

    /** RV-08: mínimo 8 caracteres con al menos una letra y un número (vacío = no se cambia). */
    @AssertTrue(message = "La contraseña debe tener al menos 8 caracteres, con al menos una letra y un número")
    private boolean isClaveSegura() {
        return clave == null || clave.isEmpty() || clave.matches("(?=.*[A-Za-z])(?=.*\\d).{8,}");
    }

    /**
     * Un administrador no tiene perfil académico; las cuentas de docentes y
     * estudiantes deben enlazar solo el perfil que corresponde a su rol.
     */
    @AssertTrue(message = "El perfil no corresponde al rol: un DOCENTE enlaza solo un docente, un ESTUDIANTE solo un estudiante y un ADMINISTRADOR ninguno")
    private boolean isPerfilCoherenteConRol() {
        if (rol == null) return true;
        switch (rol) {
            case DOCENTE:    return docente != null && estudiante == null;
            case ESTUDIANTE: return estudiante != null && docente == null;
            default:         return docente == null && estudiante == null;
        }
    }

    private static String sha256(String texto) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
