package com.pos.ventas.dto;

import lombok.*;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AsignarSucursalesRequestDTO {
    private List<Long> idsSucursal;
    private Long idSucursalPredeterminada;   // opcional: si no viene, se usa la primera
}
