package com.pos.ventas.service;

import com.pos.ventas.dto.LoginRequestDTO;
import com.pos.ventas.dto.ResponseDTO;

public interface AuthService {

    ResponseDTO login(LoginRequestDTO request);

    /** Genera un token nuevo con otra sucursal activa (requiere sesión iniciada). */
    ResponseDTO cambiarSucursal(Long idSucursal);
}
