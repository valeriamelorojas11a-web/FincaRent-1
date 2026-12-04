package com.fincarent.fincarent.reservas.controller;

import com.fincarent.fincarent.reservas.entity.ServicioExtra;
import com.fincarent.fincarent.reservas.repository.ServicioExtraRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/servicios-extras")
public class ServicioExtraRestController {

    private final ServicioExtraRepository servicioExtraRepository;

    public ServicioExtraRestController(ServicioExtraRepository servicioExtraRepository) {
        this.servicioExtraRepository = servicioExtraRepository;
    }

    @GetMapping
    public ResponseEntity<List<ServicioExtra>> listarTodos() {
        return ResponseEntity.ok(servicioExtraRepository.findAll());
    }

    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody ServicioExtra servicioExtra) {
        if (servicioExtra.getNombre() == null || servicioExtra.getNombre().isBlank()) {
            return ResponseEntity.badRequest().body("El nombre es obligatorio");
        }
        if (servicioExtra.getPrecio() == null || servicioExtra.getPrecio() <= 0) {
            return ResponseEntity.badRequest().body("El precio debe ser mayor a cero");
        }
        ServicioExtra guardado = servicioExtraRepository.save(servicioExtra);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @Valid @RequestBody ServicioExtra datos) {
        return servicioExtraRepository.findById(id)
                .map(existente -> {
                    if (datos.getNombre() == null || datos.getNombre().isBlank()) {
                        return ResponseEntity.badRequest().body("El nombre es obligatorio");
                    }
                    if (datos.getPrecio() == null || datos.getPrecio() <= 0) {
                        return ResponseEntity.badRequest().body("El precio debe ser mayor a cero");
                    }
                    existente.setNombre(datos.getNombre().trim());
                    existente.setDescripcion(datos.getDescripcion() != null ? datos.getDescripcion().trim() : "");
                    existente.setPrecio(datos.getPrecio());
                    ServicioExtra actualizado = servicioExtraRepository.save(existente);
                    return ResponseEntity.ok(actualizado);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (!servicioExtraRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        servicioExtraRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}