package com.pos.ventas.entity;

import lombok.*;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@IdClass(UsuarioSucursalId.class)
@Table(name = "usuarios_sucursales")
public class UsuarioSucursal {

    @Id
    private Long idUsuario;

    @Id
    private Long idSucursal;

    @Column(name = "es_predeterminada")
    private Boolean esPredeterminada;

    // La llena MySQL (DEFAULT CURRENT_TIMESTAMP); Hibernate solo la lee
    @Column(name = "asignado_en", insertable = false, updatable = false)
    private LocalDateTime asignadoEn;
}
