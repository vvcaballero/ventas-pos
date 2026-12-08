package com.pos.ventas.entity;

import lombok.*;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@IdClass(InventarioSucursalId.class)
@Table(name = "inventario_sucursal")
public class InventarioSucursal {

    @Id
    private Long idSucursal;

    @Id
    private Long idProducto;

    private Integer stock;

    private Integer stockMinimo;

    // La actualiza MySQL (ON UPDATE CURRENT_TIMESTAMP); Hibernate solo la lee
    @Column(name = "actualizado_en", insertable = false, updatable = false)
    private LocalDateTime actualizadoEn;
}
