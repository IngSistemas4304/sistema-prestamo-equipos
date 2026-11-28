package com.uniajc.sistemaprestamos.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniajc.sistemaprestamos.entity.DecisionSolicitud;
import com.uniajc.sistemaprestamos.entity.Solicitud;
import com.uniajc.sistemaprestamos.repository.DecisionSolicitudRepository;
import com.uniajc.sistemaprestamos.repository.SolicitudRepository;

@Service
public class DecisionSolicitudService {

    private final DecisionSolicitudRepository decisionRepository;
    private final SolicitudRepository solicitudRepository;

    public DecisionSolicitudService(
            DecisionSolicitudRepository decisionRepository,
            SolicitudRepository solicitudRepository) {

        this.decisionRepository = decisionRepository;
        this.solicitudRepository = solicitudRepository;
    }

    // Aprobar o rechazar una solicitud
    @Transactional
    public DecisionSolicitud registrarDecision(
            Long idSolicitud,
            Integer idResponsable,
            String decision,
            String observacion) {

        Solicitud solicitud = solicitudRepository.findById(idSolicitud)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La solicitud no existe."));

        // Verificar que la solicitud esté pendiente
        if (!"PENDIENTE".equalsIgnoreCase(solicitud.getEstado())) {
            throw new IllegalArgumentException(
                    "La solicitud ya fue procesada.");
        }

        // Validar la decisión
        if (!"APROBADA".equalsIgnoreCase(decision)
                && !"RECHAZADA".equalsIgnoreCase(decision)) {

            throw new IllegalArgumentException(
                    "La decisión debe ser APROBADA o RECHAZADA.");
        }

        // Crear el registro de la decisión
        DecisionSolicitud nuevaDecision = new DecisionSolicitud();

        nuevaDecision.setIdSolicitud(idSolicitud);
        nuevaDecision.setIdResponsable(idResponsable);
        nuevaDecision.setDecision(decision);
        nuevaDecision.setObservacion(observacion);
        nuevaDecision.setFechaDecision(LocalDateTime.now());

        // Actualizar el estado de la solicitud
        solicitud.setEstado(decision);

        solicitudRepository.save(solicitud);

        // Guardar la decisión
        DecisionSolicitud decisionGuardada =
                decisionRepository.save(nuevaDecision);

        /*
         * IMPORTANTE:
         * Aprobar una solicitud NO crea el préstamo.
         * El préstamo se crea posteriormente cuando el gestor
         * registra la entrega física del equipo desde el módulo
         * de préstamos.
         */

        return decisionGuardada;
    }

    // Consultar decisiones de una solicitud
    public List<DecisionSolicitud> consultarDecisiones(
            Long idSolicitud) {

        return decisionRepository.findByIdSolicitud(idSolicitud);
    }
}
