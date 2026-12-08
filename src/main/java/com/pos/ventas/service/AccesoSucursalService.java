package com.pos.ventas.service;

import com.pos.ventas.entity.Sucursal;
import com.pos.ventas.entity.Usuario;
import com.pos.ventas.entity.UsuarioSucursal;
import com.pos.ventas.repository.SucursalRepository;
import com.pos.ventas.repository.UsuarioSucursalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Reglas de acceso a sucursales. Es la única fuente de verdad: login, interceptor y servicios la usan. */
@Service
public class AccesoSucursalService {

    @Autowired
    private SucursalRepository sucursalRepository;
    @Autowired
    private UsuarioSucursalRepository usuarioSucursalRepository;

    public static boolean esAdmin(Usuario usuario) {
        return usuario != null && "ADMIN".equalsIgnoreCase(usuario.getRol());
    }

    /** ADMIN: todas las sucursales activas. Los demás: las activas que tengan asignadas. */
    public List<Sucursal> sucursalesDeUsuario(Usuario usuario) {
        if (esAdmin(usuario)) {
            return sucursalRepository.findByActivaTrueOrderByNombreAsc();
        }
        return sucursalRepository.findActivasDeUsuario(usuario.getIdUsuario());
    }

    /** true si la sucursal existe, está activa y el usuario puede operar en ella. */
    public boolean puedeOperar(Usuario usuario, Long idSucursal) {
        if (usuario == null || idSucursal == null) {
            return false;
        }
        Optional<Sucursal> sucursal = sucursalRepository.findById(idSucursal);
        if (!sucursal.isPresent() || !Boolean.TRUE.equals(sucursal.get().getActiva())) {
            return false;
        }
        return esAdmin(usuario)
                || usuarioSucursalRepository.existsByIdUsuarioAndIdSucursal(usuario.getIdUsuario(), idSucursal);
    }

    /** Sucursal con la que inicia sesión: la marcada como predeterminada, o la principal (admin), o la primera. */
    public Long sucursalPredeterminada(Usuario usuario, List<Sucursal> accesibles) {
        if (accesibles == null || accesibles.isEmpty()) {
            return null;
        }
        Set<Long> ids = new HashSet<Long>();
        for (Sucursal s : accesibles) {
            ids.add(s.getId());
        }
        for (UsuarioSucursal us : usuarioSucursalRepository.findByIdUsuario(usuario.getIdUsuario())) {
            if (Boolean.TRUE.equals(us.getEsPredeterminada()) && ids.contains(us.getIdSucursal())) {
                return us.getIdSucursal();
            }
        }
        if (esAdmin(usuario)) {
            for (Sucursal s : accesibles) {
                if (Boolean.TRUE.equals(s.getEsPrincipal())) {
                    return s.getId();
                }
            }
        }
        return accesibles.get(0).getId();
    }
}
