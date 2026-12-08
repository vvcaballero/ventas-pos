package com.pos.ventas.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Datos de la petición en curso: quién es el usuario y en qué sucursal está operando. */
@Getter
@AllArgsConstructor
public class SesionActual {
    private final Long idUsuario;    // null en modo compatibilidad sin token
    private final String username;
    private final String rol;
    private final Long idSucursal;
}
