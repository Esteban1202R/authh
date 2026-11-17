package com.ecommerce.catalogo.infraestructure.driver_adapters.jpa_repository;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemCarritoDataJpaRepository extends JpaRepository<ItemCarritoData, Long> {

    boolean existsByIdProducto(Long idProducto);
}
