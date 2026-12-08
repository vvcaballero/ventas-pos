package com.pos.ventas.repository;

import com.pos.ventas.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    // Métodos anteriores: se conservan por compatibilidad.
    long countByActivoTrue();

    Optional<Producto> findByCodigo(String codigo);

    @Query("SELECT p FROM Producto p " +
            "WHERE p.activo = true AND p.stock <= p.stockMinimo")
    List<Producto> findStockBajo();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.idProducto = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT p FROM Producto p " +
            "WHERE p.activo = true " +
            "AND NOT (" +
            "   p.codigo LIKE 'Pedido-%' " +
            "   AND NOT EXISTS (" +
            "       SELECT i FROM InventarioSucursal i " +
            "       WHERE i.idProducto = p.idProducto " +
            "       AND i.idSucursal = :idSucursal " +
            "       AND COALESCE(i.stock, 0) > 0" +
            "   )" +
            ")")
    List<Producto> findProductosVisiblesPorSucursal(
            @Param("idSucursal") Long idSucursal);

    boolean existsByCodigo(String codigo);

    // =====================================================
    // CONSULTAS POR SUCURSAL
    // =====================================================

    @Query("SELECT COUNT(DISTINCT p.idProducto) " +
            "FROM Producto p, InventarioSucursal i " +
            "WHERE p.idProducto = i.idProducto " +
            "AND i.idSucursal = :idSucursal " +
            "AND p.activo = true")
    long contarProductosPorSucursal(
            @Param("idSucursal") Long idSucursal
    );

    @Query("SELECT p FROM Producto p, InventarioSucursal i " +
            "WHERE p.idProducto = i.idProducto " +
            "AND i.idSucursal = :idSucursal " +
            "AND p.activo = true " +
            "AND COALESCE(i.stock, 0) <= COALESCE(i.stockMinimo, 0)")
    List<Producto> findStockBajoPorSucursal(
            @Param("idSucursal") Long idSucursal
    );
}