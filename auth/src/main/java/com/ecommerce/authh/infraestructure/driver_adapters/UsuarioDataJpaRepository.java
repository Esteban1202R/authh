package com.ecommerce.authh.infraestructure.driver_adapters;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

import java.util.Optional;

public interface UsuarioDataJpaRepository extends JpaRepository<UsuarioData, Long> {

    Optional<UsuarioData> findFirstByCorreo(String correo);

    // valida y descuenta en la misma sentencia, devuelve cuantas filas cambio (0 = saldo insuficiente)
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UsuarioData u set u.saldo = u.saldo - :monto where u.id = :id and u.saldo >= :monto")
    int descontarSaldo(@Param("id") Long id, @Param("monto") BigDecimal monto);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UsuarioData u set u.saldo = u.saldo + :monto where u.id = :id")
    int recargarSaldo(@Param("id") Long id, @Param("monto") BigDecimal monto);

}

