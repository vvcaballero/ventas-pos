package com.pos.ventas.service;

import com.pos.ventas.dto.AsignarSucursalesRequestDTO;
import com.pos.ventas.dto.ResponseDTO;
import com.pos.ventas.entity.Sucursal;

public interface SucursalService {

    ResponseDTO misSucursales();

    ResponseDTO listarTodas();

    ResponseDTO buscarPorId(Long id);

    ResponseDTO insertar(Sucursal request);

    ResponseDTO actualizar(Long id, Sucursal request);

    ResponseDTO eliminarLogico(Long id);

    ResponseDTO obtenerAsignaciones(Long idUsuario);

    ResponseDTO asignarSucursales(Long idUsuario, AsignarSucursalesRequestDTO request);
}
