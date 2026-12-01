package com.fincarent.fincarent.reservas.controller;

import com.fincarent.fincarent.reservas.entity.ServicioExtra;
import com.fincarent.fincarent.reservas.repository.ServicioExtraRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}