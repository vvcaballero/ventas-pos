package com.pos.ventas.dto;

import com.pos.ventas.entity.Sucursal;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class SucursalDTO {
    private Long id;
    private String codigo;
    private String nombre;
    private Boolean esPrincipal;

    public static SucursalDTO from(Sucursal s) {
        return new SucursalDTO(s.getId(), s.getCodigo(), s.getNombre(), s.getEsPrincipal());
    }
}
