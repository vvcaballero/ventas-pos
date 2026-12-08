package com.pos.ventas.entity;

import lombok.*;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "sucursales")
public class Sucursal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String codigo;
    private String nombre;
    private String direccion;
    private String telefono;

    @Column(name = "es_principal")
    private Boolean esPrincipal;

    private Boolean activa;

    // La llena MySQL (DEFAULT CURRENT_TIMESTAMP); Hibernate solo la lee
    @Column(name = "creado_en", insertable = false, updatable = false)
    private LocalDateTime creadoEn;
}
