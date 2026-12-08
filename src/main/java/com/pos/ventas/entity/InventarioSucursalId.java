package com.pos.ventas.entity;

import lombok.*;
import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class InventarioSucursalId implements Serializable {
    private Long idSucursal;
    private Long idProducto;
}
