package com.ecommerce.catalogo.infraestructure.driver_adapters.jpa_repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CarritoDataJpaRepository extends JpaRepository<CarritoData, Long> {

    Optional<CarritoData> findFirstByIdUsuarioAndEstado(Long idUsuario, String estado);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CarritoData c set c.estado = :nuevo where c.id = :id and c.estado = :actual")
    int cambiarEstado(@Param("id") Long id, @Param("actual") String actual, @Param("nuevo") String nuevo);
}
