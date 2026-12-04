package com.fincarent.fincarent.reservas.service;

import com.fincarent.fincarent.reservas.entity.Reserva;
import com.fincarent.fincarent.reservas.entity.ServicioExtra;
import com.fincarent.fincarent.reservas.repository.ReservaRepository;
import com.fincarent.fincarent.reservas.repository.ServicioExtraRepository;
import com.fincarent.fincarent.usuarios.model.TipoUsuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final ServicioExtraRepository servicioExtraRepository;

    public ReservaService(ReservaRepository reservaRepository,
                          ServicioExtraRepository servicioExtraRepository) {
        this.reservaRepository = reservaRepository;
        this.servicioExtraRepository = servicioExtraRepository;
    }

    public List<Reserva> listarReservas(TipoUsuario rolSolicitante) {
        if (rolSolicitante != TipoUsuario.ADMINISTRADOR
                && rolSolicitante != TipoUsuario.PROPIETARIO
                && rolSolicitante != TipoUsuario.CLIENTE) {
            throw new IllegalArgumentException("Solo un ADMINISTRADOR, PROPIETARIO o CLIENTE puede listar reservas");
        }
        return reservaRepository.findAll();
    }

    public Reserva obtenerPorId(Long id, TipoUsuario rolSolicitante) {
        if (rolSolicitante != TipoUsuario.ADMINISTRADOR
                && rolSolicitante != TipoUsuario.PROPIETARIO
                && rolSolicitante != TipoUsuario.CLIENTE) {
            throw new IllegalArgumentException("Solo un ADMINISTRADOR, PROPIETARIO o CLIENTE puede consultar una reserva por ID");
        }
        return reservaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reserva no encontrada con id: " + id));
    }

    @Transactional
    public Reserva crearReserva(Reserva reserva, TipoUsuario rolSolicitante) {
        TipoUsuario rolEfectivo = (rolSolicitante != null) ? rolSolicitante : TipoUsuario.CLIENTE;
        if (rolEfectivo != TipoUsuario.CLIENTE && rolEfectivo != TipoUsuario.ADMINISTRADOR) {
            throw new IllegalArgumentException("Solo un CLIENTE o ADMINISTRADOR puede crear una reserva");
        }

        if (reserva.getFinca() != null) {
            reserva.setFinca(reserva.getFinca().trim());
        }

        validarFechas(reserva.getFechaEntrada(), reserva.getFechaSalida());
        validarDisponibilidadFinca(reserva.getFinca(), reserva.getFechaEntrada(), reserva.getFechaSalida(), null);

        if (reserva.getEstado() == null || reserva.getEstado().isBlank()) {
            reserva.setEstado("Confirmada");
        } else {
            reserva.setEstado(reserva.getEstado().trim());
        }

        // Asociar servicios extras elegidos en el modal y sumar su costo al precio total
        procesarServiciosExtras(reserva, reserva.getPrecio());

        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva actualizarReserva(Long id, Reserva datosActualizados, TipoUsuario rolSolicitante) {
        if (rolSolicitante != TipoUsuario.ADMINISTRADOR && rolSolicitante != TipoUsuario.PROPIETARIO) {
            throw new IllegalArgumentException("Solo un ADMINISTRADOR o PROPIETARIO puede actualizar una reserva");
        }

        Reserva existente = reservaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reserva no encontrada con id: " + id));

        String fincaEfectiva = (datosActualizados.getFinca() != null && !datosActualizados.getFinca().isBlank())
                ? datosActualizados.getFinca().trim()
                : existente.getFinca().trim();

        LocalDate entrada = (datosActualizados.getFechaEntrada() != null)
                ? datosActualizados.getFechaEntrada()
                : existente.getFechaEntrada();
        LocalDate salida = (datosActualizados.getFechaSalida() != null)
                ? datosActualizados.getFechaSalida()
                : existente.getFechaSalida();

        validarFechas(entrada, salida);
        validarDisponibilidadFinca(fincaEfectiva, entrada, salida, existente.getId());

        existente.setNombre(datosActualizados.getNombre());
        existente.setCorreo(datosActualizados.getCorreo());
        existente.setTelefono(datosActualizados.getTelefono());
        existente.setFinca(fincaEfectiva);
        existente.setFechaEntrada(entrada);
        existente.setFechaSalida(salida);

        if (datosActualizados.getEstado() != null && !datosActualizados.getEstado().isBlank()) {
            existente.setEstado(datosActualizados.getEstado().trim());
        }

        existente.setServiciosExtras(datosActualizados.getServiciosExtras());
        procesarServiciosExtras(existente, datosActualizados.getPrecio());

        return reservaRepository.save(existente);
    }

    @Transactional
    public Reserva actualizarEstado(Long id, String nuevoEstado, TipoUsuario rolSolicitante) {
        if (rolSolicitante != TipoUsuario.ADMINISTRADOR
                && rolSolicitante != TipoUsuario.PROPIETARIO
                && rolSolicitante != TipoUsuario.CLIENTE) {
            throw new IllegalArgumentException("Solo un ADMINISTRADOR, PROPIETARIO o CLIENTE puede cambiar el estado de una reserva");
        }
        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            throw new IllegalArgumentException("El nuevo estado es obligatorio");
        }

        String estadoLimpio = nuevoEstado.trim();
        if (rolSolicitante == TipoUsuario.CLIENTE && !estadoLimpio.toLowerCase().startsWith("cancel")) {
            throw new IllegalArgumentException("Un CLIENTE solo puede cancelar su reserva");
        }

        Reserva reserva = reservaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reserva no encontrada con id: " + id));

        // Si se confirma o reactiva la reserva (no es cancelada), verificar que no cruce con otra activa
        if (!estadoLimpio.toLowerCase().startsWith("cancel")) {
            validarDisponibilidadFinca(
                    reserva.getFinca(),
                    reserva.getFechaEntrada(),
                    reserva.getFechaSalida(),
                    reserva.getId()
            );
        }

        reserva.setEstado(estadoLimpio);
        return reservaRepository.save(reserva);
    }

    @Transactional
    public void eliminarReserva(Long id, TipoUsuario rolSolicitante) {
        if (rolSolicitante != TipoUsuario.ADMINISTRADOR) {
            throw new IllegalArgumentException("Solo un ADMINISTRADOR puede eliminar una reserva");
        }
        Reserva existente = reservaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reserva no encontrada con id: " + id));
        reservaRepository.delete(existente);
    }

    private void procesarServiciosExtras(Reserva reserva, Integer precioBase) {
        int base = (precioBase != null) ? precioBase : 0;
        if (reserva.getServiciosExtras() != null && !reserva.getServiciosExtras().isEmpty()) {
            List<Long> ids = reserva.getServiciosExtras().stream()
                    .map(ServicioExtra::getId)
                    .toList();
            List<ServicioExtra> extrasReales = servicioExtraRepository.findAllById(ids);
            reserva.setServiciosExtras(extrasReales);

            int totalExtras = extrasReales.stream()
                    .mapToInt(ServicioExtra::getPrecio)
                    .sum();
            reserva.setPrecio(base + totalExtras);
        } else {
            reserva.setServiciosExtras(new ArrayList<>());
            reserva.setPrecio(base);
        }
    }

    private void validarFechas(LocalDate fechaEntrada, LocalDate fechaSalida) {
        if (fechaEntrada == null || fechaSalida == null) {
            throw new IllegalArgumentException("Las fechas de entrada y salida son obligatorias");
        }
        if (!fechaSalida.isAfter(fechaEntrada)) {
            throw new IllegalArgumentException("La fecha de salida debe ser posterior a la fecha de entrada");
        }
    }

    private void validarDisponibilidadFinca(String finca, LocalDate fechaEntrada, LocalDate fechaSalida, Long excluirId) {
        if (finca == null || finca.isBlank()) {
            throw new IllegalArgumentException("La finca es obligatoria");
        }
        boolean ocupada = reservaRepository.existeCruceReserva(
                finca.trim(),
                fechaEntrada,
                fechaSalida,
                excluirId
        );
        if (ocupada) {
            throw new IllegalArgumentException("La finca '" + finca.trim() + "' ya tiene una reserva en esas fechas");
        }
    }
}