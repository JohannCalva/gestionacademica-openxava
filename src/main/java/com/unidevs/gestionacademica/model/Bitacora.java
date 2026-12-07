package com.unidevs.gestionacademica.model;

import java.math.*;
import java.time.*;
import java.util.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.openxava.annotations.*;

import lombok.*;

/**
 * Bitácora de auditoría: rectificaciones de notas, autorizaciones fuera de
 * plazo y cierres de período (RF 7.4, RF 7.5, RF 10). Tabla: bitacora (Fig. 5).
 *
 * Es inmutable (solo inserción y lectura): todos los campos son de solo lectura
 * una vez creado el registro (@ReadOnly(onCreate = false)). Impedir el borrado
 * y generar los eventos automáticamente desde las acciones de rectificar y
 * cerrar es de la fase 3.
 */
@Entity
@Table(name = "bitacora")
@View(members =
    "evento [ tipoEvento, fechaHora; usuario; periodo ];" +
    "nota [ calificacion; valorAnterior, valorNuevo ];" +
    "autorizacion;" +
    "motivo")
@Tab(properties = "fechaHora, tipoEvento, usuario.nombreUsuario, periodo.nombre, " +
                  "calificacion.componente.nombre, valorAnterior, valorNuevo, motivo",
     defaultOrder = "${fechaHora} desc")
@Getter @Setter
public class Bitacora {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** Quién realizó el evento. */
    @ReadOnly(onCreate = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    @DescriptionsList(descriptionProperties = "nombreUsuario, rol")
    Usuario usuario;

    @ReadOnly(onCreate = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "periodo_id", nullable = false)
    @DescriptionsList(descriptionProperties = "nombre")
    PeriodoLectivo periodo;

    /** Nota afectada. Opcional: los cierres de período no tienen nota. */
    @ReadOnly(onCreate = false)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calificacion_id")
    @DescriptionsList(descriptionProperties =
        "matricula.estudiante.apellidos, matricula.estudiante.nombres, asignatura.codigo, componente.nombre, valor")
    Calificacion calificacion;

    /** RF 7.5: autorización del administrador que permite esta rectificación (autorreferencia). */
    @ReadOnly(onCreate = false)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autorizacion_id")
    @DescriptionsList(descriptionProperties = "fechaHora, usuario.nombreUsuario, motivo",
                      condition = "${tipoEvento} = 'AUTORIZACION'")
    Bitacora autorizacion;

    /** Lo fija el sistema al registrar el evento. */
    @ReadOnly
    @Column(name = "fecha_hora", nullable = false)
    LocalDateTime fechaHora;

    @Required
    @ReadOnly(onCreate = false)
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evento", length = 15, nullable = false)
    TipoEvento tipoEvento;

    /**
     * RF 7.4 / RF 7.5: motivo obligatorio de al menos 10 caracteres.
     * El ER lo define como TEXT; se usa VARCHAR(1000) porque columnDefinition="TEXT"
     * no es portable a HSQLDB (desarrollo) y PostgreSQL (producción) a la vez.
     */
    @Required
    @ReadOnly(onCreate = false)
    @TextArea
    @Size(min = 10, max = 1000, message = "El motivo debe tener entre 10 y 1000 caracteres")
    @Column(length = 1000, nullable = false)
    String motivo;

    /** RV-07. Valor de la nota antes de la rectificación. */
    @ReadOnly(onCreate = false)
    @DecimalMin("0.00") @DecimalMax("10.00")
    @Digits(integer = 2, fraction = 2)
    @Column(name = "valor_anterior", precision = 4, scale = 2)
    BigDecimal valorAnterior;

    /** RV-07. Valor de la nota después de la rectificación. */
    @ReadOnly(onCreate = false)
    @DecimalMin("0.00") @DecimalMax("10.00")
    @Digits(integer = 2, fraction = 2)
    @Column(name = "valor_nuevo", precision = 4, scale = 2)
    BigDecimal valorNuevo;

    @PrePersist
    void alCrear() {
        fechaHora = LocalDateTime.now();
    }

    /**
     * RF 7.4: una rectificación indica la nota y un valor nuevo distinto del anterior.
     * Los demás eventos no llevan valores de nota.
     */
    @AssertTrue(message = "Una RECTIFICACIÓN necesita la calificación y un valor nuevo distinto del anterior; los demás eventos no llevan valores de nota")
    private boolean isDatosDeNotaCoherentes() {
        if (tipoEvento == null) return true;
        if (tipoEvento == TipoEvento.RECTIFICACION) {
            return calificacion != null && valorNuevo != null
                && (valorAnterior == null || valorAnterior.compareTo(valorNuevo) != 0);
        }
        return valorAnterior == null && valorNuevo == null;
    }

    /** Un CIERRE de período (RF 10) no se refiere a ninguna nota. */
    @AssertTrue(message = "Un CIERRE de período no se refiere a ninguna calificación")
    private boolean isCierreSinCalificacion() {
        return tipoEvento != TipoEvento.CIERRE || calificacion == null;
    }

    /** RF 7.5 / RF 10: autorizar rectificaciones y cerrar el período es exclusivo del administrador. */
    @AssertTrue(message = "Solo un usuario ADMINISTRADOR puede registrar autorizaciones y cierres de período")
    private boolean isEventoDeAdministrador() {
        if (tipoEvento == null || usuario == null || tipoEvento == TipoEvento.RECTIFICACION) return true;
        return usuario.getRol() == Rol.ADMINISTRADOR;
    }

    /** RF 7.5: solo una rectificación puede apoyarse en una autorización, y esta debe ser de tipo AUTORIZACION. */
    @AssertTrue(message = "Solo una RECTIFICACIÓN puede referirse a una autorización, y esta debe ser un evento de tipo AUTORIZACIÓN")
    private boolean isAutorizacionValida() {
        if (autorizacion == null) return true;
        return tipoEvento == TipoEvento.RECTIFICACION && autorizacion.getTipoEvento() == TipoEvento.AUTORIZACION;
    }

    /** La calificación debe pertenecer al período del evento. */
    @AssertTrue(message = "La calificación no pertenece al período lectivo indicado")
    private boolean isCalificacionDelPeriodo() {
        if (calificacion == null || periodo == null) return true;
        return Objects.equals(calificacion.getMatricula().getParalelo().getPeriodo().getId(), periodo.getId());
    }
}
