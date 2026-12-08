package com.pos.ventas.repository;

import com.pos.ventas.entity.Sucursal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SucursalRepository extends JpaRepository<Sucursal, Long> {

    List<Sucursal> findByActivaTrueOrderByNombreAsc();

    Optional<Sucursal> findFirstByEsPrincipalTrueOrderByIdAsc();

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByNombreIgnoreCase(String nombre);

    // Sucursales activas asignadas a un usuario (tabla usuarios_sucursales)
    @Query("SELECT s FROM Sucursal s " +
            "WHERE s.activa = true " +
            "AND s.id IN (SELECT us.idSucursal FROM UsuarioSucursal us WHERE us.idUsuario = :idUsuario) " +
            "ORDER BY s.nombre")
    List<Sucursal> findActivasDeUsuario(@Param("idUsuario") Long idUsuario);
}
