package com.fincarent.fincarent.reservas.controller;

import com.fincarent.fincarent.reservas.entity.Reserva;
import com.fincarent.fincarent.reservas.service.ReservaService;
import com.fincarent.fincarent.usuarios.model.TipoUsuario;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservas")
public class ReservaRestController {

    private final ReservaService reservaService;

    public ReservaRestController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public ResponseEntity<List<Reserva>> listar(
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        return ResponseEntity.ok(reservaService.listarReservas(rolSolicitante));
    }

    @GetMapping("/ventas-propietario")
    public ResponseEntity<?> listarVentasPropietario(
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        if (rolSolicitante != TipoUsuario.PROPIETARIO) {
            throw new IllegalArgumentException("Acceso denegado: solo el PROPIETARIO puede consultar la tabla de arrendamientos y ventas");
        }
        List<Reserva> reservas = reservaService.listarReservas(rolSolicitante);
        int totalIngresos = reservas.stream()
                .filter(r -> !"Cancelada".equalsIgnoreCase(r.getEstado()))
                .mapToInt(Reserva::getPrecio)
                .sum();

        return ResponseEntity.ok(Map.of(
                "arrendamientos", reservas,
                "totalIngresos", totalIngresos,
                "cantidadReservas", reservas.size()
        ));
    }

    @GetMapping("/reporte/csv")
    public ResponseEntity<byte[]> exportarReporteCsv(
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        if (rolSolicitante != TipoUsuario.ADMINISTRADOR && rolSolicitante != TipoUsuario.PROPIETARIO) {
            throw new IllegalArgumentException("Solo un ADMINISTRADOR o PROPIETARIO puede descargar el reporte");
        }

        List<Reserva> reservas = reservaService.listarReservas(rolSolicitante);
        StringBuilder csv = new StringBuilder();
        csv.append("\uFEFF");
        csv.append("ID;Finca;Cliente;Correo;Fecha Entrada;Fecha Salida;Estado;Precio\n");

        for (Reserva r : reservas) {
            csv.append(r.getId() != null ? r.getId() : "").append(";")
               .append(escaparCsv(r.getFinca())).append(";")
               .append(escaparCsv(r.getNombre())).append(";")
               .append(escaparCsv(r.getCorreo())).append(";")
               .append(r.getFechaEntrada() != null ? r.getFechaEntrada() : "").append(";")
               .append(r.getFechaSalida() != null ? r.getFechaSalida() : "").append(";")
               .append(escaparCsv(r.getEstado())).append(";")
               .append(r.getPrecio())
               .append("\n");
        }

        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte-reservas.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Reserva> obtenerPorId(
            @PathVariable Long id,
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        return ResponseEntity.ok(reservaService.obtenerPorId(id, rolSolicitante));
    }

    @PostMapping
    public ResponseEntity<Reserva> crear(
            @Valid @RequestBody Reserva reserva,
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        Reserva creada = reservaService.crearReserva(reserva, rolSolicitante);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Reserva> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody Reserva reserva,
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        Reserva actualizada = reservaService.actualizarReserva(id, reserva, rolSolicitante);
        return ResponseEntity.ok(actualizada);
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<Reserva> actualizarEstado(
            @PathVariable Long id,
            @RequestParam String estado,
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        Reserva actualizada = reservaService.actualizarEstado(id, estado, rolSolicitante);
        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            @RequestHeader(value = "X-Rol", required = false) TipoUsuario rolSolicitante
    ) {
        reservaService.eliminarReserva(id, rolSolicitante);
        return ResponseEntity.noContent().build();
    }

    private String escaparCsv(String valor) {
        if (valor == null) return "";
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}