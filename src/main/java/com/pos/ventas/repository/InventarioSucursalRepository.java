
package com.pos.ventas.repository;

import com.pos.ventas.entity.InventarioSucursal;
import com.pos.ventas.entity.InventarioSucursalId;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InventarioSucursalRepository
        extends JpaRepository<InventarioSucursal, InventarioSucursalId> {

    Optional<InventarioSucursal> findByIdSucursalAndIdProducto(
            Long idSucursal,
            Long idProducto
    );

    List<InventarioSucursal> findByIdSucursal(Long idSucursal);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventarioSucursal i " +
            "WHERE i.idSucursal = :idSucursal " +
            "AND i.idProducto = :idProducto")
    Optional<InventarioSucursal> findByIdForUpdate(
            @Param("idSucursal") Long idSucursal,
            @Param("idProducto") Long idProducto
    );
}
