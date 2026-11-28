package com.uniajc.sistemaprestamos.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniajc.sistemaprestamos.entity.Equipo;
import com.uniajc.sistemaprestamos.entity.Solicitud;
import com.uniajc.sistemaprestamos.repository.EquipoRepository;
import com.uniajc.sistemaprestamos.repository.SolicitudRepository;
import com.uniajc.sistemaprestamos.repository.UsuarioRepository;

@Service
public class SolicitudService {

    private final SolicitudRepository solicitudRepository;
    private final EquipoRepository equipoRepository;
    private final UsuarioRepository usuarioRepository;

    public SolicitudService(
            SolicitudRepository solicitudRepository,
            EquipoRepository equipoRepository,
            UsuarioRepository usuarioRepository) {

        this.solicitudRepository = solicitudRepository;
        this.equipoRepository = equipoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // HU-05 y HU-06: Registrar una solicitud
    @Transactional
    public Solicitud registrarSolicitud(Solicitud solicitud) {

        // Validar fechas
        if (solicitud.getFechaInicio() == null ||
            solicitud.getFechaFin() == null) {

            throw new IllegalArgumentException(
                    "Las fechas son obligatorias");
        }

        if (solicitud.getFechaInicio().isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "La fecha de inicio no puede ser anterior a hoy");
        }

        if (!solicitud.getFechaFin().isAfter(
                solicitud.getFechaInicio())) {

            throw new IllegalArgumentException(
                    "La fecha de devolución debe ser posterior a la fecha de inicio");
        }

        // Validar usuario y equipo
        if (solicitud.getIdUsuario() == null ||
            solicitud.getIdEquipo() == null) {

            throw new IllegalArgumentException(
                    "Debe indicar el usuario y el equipo");
        }

        // Verificar que el usuario exista
        usuarioRepository.findById(solicitud.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El usuario seleccionado no existe"));

        // Validar motivo
        if (solicitud.getMotivo() == null ||
            solicitud.getMotivo().isBlank()) {

            throw new IllegalArgumentException(
                    "Debe escribir el motivo de la solicitud");
        }

        // Verificar que el equipo exista
        Equipo equipo = equipoRepository.findById(
                solicitud.getIdEquipo())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El equipo seleccionado no existe"));

        // Verificar disponibilidad
        if (!"DISPONIBLE".equalsIgnoreCase(
                equipo.getEstado())) {

            throw new IllegalArgumentException(
                    "El equipo no está disponible para solicitudes");
        }

        // Verificar cruce de fechas
        boolean existeCruce = solicitudRepository
                .existsByIdEquipoAndEstadoInAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                        solicitud.getIdEquipo(),
                        List.of("PENDIENTE", "APROBADA"),
                        solicitud.getFechaFin(),
                        solicitud.getFechaInicio()
                );

        if (existeCruce) {

            throw new IllegalArgumentException(
                    "El equipo ya tiene una solicitud para esas fechas");
        }

        // Registrar solicitud
        solicitud.setFechaSolicitud(LocalDate.now());
        solicitud.setEstado("PENDIENTE");

        return solicitudRepository.save(solicitud);
    }

    // HU-08: Consultar todas las solicitudes
    public List<Solicitud> listarSolicitudes() {

        return solicitudRepository.findAll();
    }

    // HU-08: Consultar solicitudes de un usuario
    public List<Solicitud> consultarPorUsuario(Integer idUsuario) {

        if (idUsuario == null) {
            throw new IllegalArgumentException(
                    "Debe indicar un usuario válido");
        }

        return solicitudRepository.findByIdUsuario(idUsuario);
    }

    // HU-09: Consultar solicitudes pendientes
    public List<Solicitud> consultarPendientes() {

        return solicitudRepository.findByEstadoIgnoreCase(
                "PENDIENTE");
    }

    // HU-07: Cancelar una solicitud pendiente
    @Transactional
    public Solicitud cancelarSolicitud(
            Long idSolicitud,
            Integer idUsuario) {

        if (idSolicitud == null || idUsuario == null) {
            throw new IllegalArgumentException(
                    "Debe indicar una solicitud y un usuario válidos");
        }

        Solicitud solicitud = solicitudRepository.findById(
                idSolicitud)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La solicitud no existe"));

        // Verificar que la solicitud pertenezca al usuario
        if (solicitud.getIdUsuario() == null ||
            !solicitud.getIdUsuario().equals(idUsuario)) {

            throw new IllegalArgumentException(
                    "No puedes cancelar una solicitud de otro usuario");
        }

        // Solo se pueden cancelar solicitudes pendientes
        if (!"PENDIENTE".equalsIgnoreCase(
                solicitud.getEstado())) {

            throw new IllegalArgumentException(
                    "Solo puedes cancelar solicitudes pendientes");
        }

        solicitud.setEstado("CANCELADA");

        return solicitudRepository.save(solicitud);
    }
}
