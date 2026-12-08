
package com.pos.ventas.repository;

import com.pos.ventas.entity.MovimientoInventario;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Long> {

    // Movimientos de un producto (método anterior).
    List<MovimientoInventario> findByIdProductoOrderByFechaDesc(
            Long idProducto
    );

    // Movimientos de una sucursal.
    List<MovimientoInventario> findByIdSucursalOrderByFechaDesc(
            Long idSucursal
    );

    // Movimientos de un producto dentro de una sucursal.
    List<MovimientoInventario> findByIdProductoAndIdSucursalOrderByFechaDesc(
            Long idProducto,
            Long idSucursal
    );

    @Query("SELECT m FROM MovimientoInventario m ORDER BY m.fecha DESC")
    List<MovimientoInventario> findRecientes(Pageable pageable);

    // Consulta de movimientos recientes por sucursal.
    @Query("SELECT m FROM MovimientoInventario m " +
            "WHERE m.idSucursal = :idSucursal " +
            "ORDER BY m.fecha DESC")
    List<MovimientoInventario> findRecientesPorSucursal(
            @Param("idSucursal") Long idSucursal,
            Pageable pageable
    );
}
