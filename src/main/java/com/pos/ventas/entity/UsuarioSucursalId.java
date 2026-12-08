package com.pos.ventas.entity;

import lombok.*;
import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class UsuarioSucursalId implements Serializable {
    private Long idUsuario;
    private Long idSucursal;
}
