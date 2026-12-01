package com.fincarent.fincarent.reservas;

import com.fincarent.fincarent.reservas.entity.ServicioExtra;
import com.fincarent.fincarent.reservas.repository.ServicioExtraRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initServiciosExtras(ServicioExtraRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                repo.saveAll(List.of(
                    new ServicioExtra("Empleada de servicios generales", "Aseo diario, arreglo de habitaciones y lavandería", 80000),
                    new ServicioExtra("Chef privado", "Preparación de desayuno, almuerzo y cena típica", 150000),
                    new ServicioExtra("Transporte ida y vuelta", "Traslado privado desde la ciudad hasta la finca", 120000),
                    new ServicioExtra("Decoración para eventos", "Ambientación especial para cumpleaños o aniversarios", 100000),
                    new ServicioExtra("Kit BBQ y leña", "Carbón, leña seca, parrilla lista y utensilios", 45000)
                ));
            }
        };
    }
}