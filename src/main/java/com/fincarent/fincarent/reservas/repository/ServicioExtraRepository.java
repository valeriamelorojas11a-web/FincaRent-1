package com.fincarent.fincarent.reservas.repository;

import com.fincarent.fincarent.reservas.entity.ServicioExtra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ServicioExtraRepository extends JpaRepository<ServicioExtra, Long> {
}