package com.ecommerce.catalogo.infraestructure.driver_adapters.jpa_repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoDataJpaRepository extends JpaRepository<ProductoData, Long> {

    // valida y descuenta en la misma sentencia (0 filas = no alcanza el stock)
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ProductoData p set p.stock = p.stock - :cantidad where p.id = :id and p.stock >= :cantidad")
    int descontarStock(@Param("id") Long id, @Param("cantidad") Integer cantidad);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ProductoData p set p.stock = p.stock + :cantidad where p.id = :id")
    int devolverStock(@Param("id") Long id, @Param("cantidad") Integer cantidad);
}
