package com.pos.ventas.repository;

import com.pos.ventas.entity.UsuarioSucursal;
import com.pos.ventas.entity.UsuarioSucursalId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UsuarioSucursalRepository extends JpaRepository<UsuarioSucursal, UsuarioSucursalId> {

    List<UsuarioSucursal> findByIdUsuario(Long idUsuario);

    boolean existsByIdUsuarioAndIdSucursal(Long idUsuario, Long idSucursal);
}
