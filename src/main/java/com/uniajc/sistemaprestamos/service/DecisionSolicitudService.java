package com.uniajc.sistemaprestamos.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniajc.sistemaprestamos.entity.DecisionSolicitud;
import com.uniajc.sistemaprestamos.entity.Solicitud;
import com.uniajc.sistemaprestamos.entity.Usuario;
import com.uniajc.sistemaprestamos.repository.DecisionSolicitudRepository;
import com.uniajc.sistemaprestamos.repository.SolicitudRepository;
import com.uniajc.sistemaprestamos.repository.UsuarioRepository;

@Service
public class DecisionSolicitudService {

    private final DecisionSolicitudRepository decisionRepository;
    private final SolicitudRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;

    public DecisionSolicitudService(
            DecisionSolicitudRepository decisionRepository,
            SolicitudRepository solicitudRepository,
            UsuarioRepository usuarioRepository) {

        this.decisionRepository = decisionRepository;
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Aprobar o rechazar una solicitud
    @Transactional
    public DecisionSolicitud registrarDecision(
            Long idSolicitud,
            Integer idResponsable,
            String decision,
            String observacion) {

        // Validar identificadores
        if (idSolicitud == null || idResponsable == null) {
            throw new IllegalArgumentException(
                    "Debe indicar una solicitud y un responsable válidos.");
        }

        // Verificar que el responsable exista
        Usuario responsable = usuarioRepository.findById(idResponsable)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El responsable no existe."));

        // Verificar que tenga un rol autorizado
        if (responsable.getRol() == null ||
            responsable.getRol().getCodigo() == null) {

            throw new IllegalArgumentException(
                    "El responsable no tiene un rol configurado.");
        }

        String codigoRol = responsable.getRol()
                .getCodigo()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!codigoRol.equals("ADMIN") &&
            !codigoRol.equals("ENCARGADO")) {

            throw new IllegalArgumentException(
                    "No tienes permisos para registrar decisiones.");
        }

        // Validar la decisión
        if (decision == null || decision.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar una decisión.");
        }

        String decisionNormalizada = decision.trim()
                .toUpperCase(Locale.ROOT);

        if (!decisionNormalizada.equals("APROBADA") &&
            !decisionNormalizada.equals("RECHAZADA")) {

            throw new IllegalArgumentException(
                    "La decisión debe ser APROBADA o RECHAZADA.");
        }

        // Buscar solicitud
        Solicitud solicitud = solicitudRepository.findById(idSolicitud)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La solicitud no existe."));

        // Verificar que la solicitud esté pendiente
        if (!"PENDIENTE".equalsIgnoreCase(solicitud.getEstado())) {
            throw new IllegalArgumentException(
                    "La solicitud ya fue procesada.");
        }

        // Crear el registro de la decisión
        DecisionSolicitud nuevaDecision = new DecisionSolicitud();

        nuevaDecision.setIdSolicitud(idSolicitud);
        nuevaDecision.setIdResponsable(idResponsable);
        nuevaDecision.setDecision(decisionNormalizada);
        nuevaDecision.setObservacion(observacion);
        nuevaDecision.setFechaDecision(LocalDateTime.now());

        // Actualizar el estado de la solicitud
        solicitud.setEstado(decisionNormalizada);

        solicitudRepository.save(solicitud);

        // Guardar la decisión
        DecisionSolicitud decisionGuardada =
                decisionRepository.save(nuevaDecision);

        /*
         * Aprobar una solicitud NO crea el préstamo.
         * El préstamo se crea posteriormente cuando el encargado
         * registra la entrega física del equipo.
         */

        return decisionGuardada;
    }

    // Consultar decisiones de una solicitud
    public List<DecisionSolicitud> consultarDecisiones(
            Long idSolicitud) {

        if (idSolicitud == null) {
            throw new IllegalArgumentException(
                    "Debe indicar una solicitud válida.");
        }

        return decisionRepository.findByIdSolicitud(idSolicitud);
    }
}
