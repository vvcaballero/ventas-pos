package com.pos.ventas.service;

import com.pos.ventas.dto.AsignarSucursalesRequestDTO;
import com.pos.ventas.dto.ResponseDTO;
import com.pos.ventas.dto.SucursalDTO;
import com.pos.ventas.entity.Sucursal;
import com.pos.ventas.entity.Usuario;
import com.pos.ventas.entity.UsuarioSucursal;
import com.pos.ventas.repository.SucursalRepository;
import com.pos.ventas.repository.UsuarioRepository;
import com.pos.ventas.repository.UsuarioSucursalRepository;
import com.pos.ventas.security.ContextoSesion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SucursalServiceImpl implements SucursalService {

    @Autowired
    private SucursalRepository sucursalRepository;
    @Autowired
    private UsuarioSucursalRepository usuarioSucursalRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private AccesoSucursalService accesoService;

    private ResponseDTO ok(Object body) {
        ResponseDTO response = new ResponseDTO();
        response.setMensaje("OK");
        response.setBody(body);
        return response;
    }

    private ResponseDTO error(String texto, Exception e) {
        ResponseDTO response = new ResponseDTO();
        response.setMensaje(texto + ": " + e.getMessage());
        response.setBody(null);
        return response;
    }

    private boolean vacio(String s) {
        return s == null || s.trim().isEmpty();
    }

    private void exigirAdmin() {
        if (!ContextoSesion.esAdmin()) {
            throw new IllegalArgumentException("Solo el administrador general puede realizar esta acción");
        }
    }

    private Usuario usuarioActual() {
        Long idUsuario = ContextoSesion.idUsuario();
        if (idUsuario == null) {
            throw new IllegalArgumentException("Debes iniciar sesión");
        }
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
    }

    @Override
    public ResponseDTO misSucursales() {
        try {
            Usuario usuario = usuarioActual();
            List<SucursalDTO> lista = new ArrayList<SucursalDTO>();
            for (Sucursal s : accesoService.sucursalesDeUsuario(usuario)) {
                lista.add(SucursalDTO.from(s));
            }
            return ok(lista);
        } catch (Exception e) {
            return error("Error al consultar tus sucursales", e);
        }
    }

    @Override
    public ResponseDTO listarTodas() {
        try {
            exigirAdmin();
            return ok(sucursalRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")));
        } catch (Exception e) {
            return error("Error al listar sucursales", e);
        }
    }

    @Override
    public ResponseDTO buscarPorId(Long id) {
        try {
            Usuario usuario = usuarioActual();
            Sucursal sucursal = sucursalRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Sucursal no encontrada con ID: " + id));
            if (!AccesoSucursalService.esAdmin(usuario) && !accesoService.puedeOperar(usuario, id)) {
                throw new IllegalArgumentException("No tienes acceso a esa sucursal");
            }
            return ok(sucursal);
        } catch (Exception e) {
            return error("Error al buscar la sucursal", e);
        }
    }

    @Override
    public ResponseDTO insertar(Sucursal request) {
        try {
            exigirAdmin();
            if (request == null || vacio(request.getCodigo()) || vacio(request.getNombre())) {
                throw new IllegalArgumentException("El código y el nombre de la sucursal son obligatorios");
            }
            String codigo = request.getCodigo().trim().toUpperCase();
            String nombre = request.getNombre().trim();
            if (sucursalRepository.existsByCodigoIgnoreCase(codigo)) {
                throw new IllegalArgumentException("Ya existe una sucursal con el código: " + codigo);
            }
            if (sucursalRepository.existsByNombreIgnoreCase(nombre)) {
                throw new IllegalArgumentException("Ya existe una sucursal con el nombre: " + nombre);
            }

            Sucursal nueva = new Sucursal();
            nueva.setCodigo(codigo);
            nueva.setNombre(nombre);
            nueva.setDireccion(request.getDireccion());
            nueva.setTelefono(request.getTelefono());
            nueva.setEsPrincipal(false);   // la principal ya existe y es única
            nueva.setActiva(true);
            return ok(sucursalRepository.save(nueva));
        } catch (Exception e) {
            return error("Error al insertar sucursal", e);
        }
    }

    @Override
    public ResponseDTO actualizar(Long id, Sucursal request) {
        try {
            exigirAdmin();
            Sucursal sucursal = sucursalRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Sucursal no encontrada con ID: " + id));

            if (!vacio(request.getCodigo())) {
                String codigo = request.getCodigo().trim().toUpperCase();
                if (!codigo.equalsIgnoreCase(sucursal.getCodigo())
                        && sucursalRepository.existsByCodigoIgnoreCase(codigo)) {
                    throw new IllegalArgumentException("Ya existe una sucursal con el código: " + codigo);
                }
                sucursal.setCodigo(codigo);
            }
            if (!vacio(request.getNombre())) {
                String nombre = request.getNombre().trim();
                if (!nombre.equalsIgnoreCase(sucursal.getNombre())
                        && sucursalRepository.existsByNombreIgnoreCase(nombre)) {
                    throw new IllegalArgumentException("Ya existe una sucursal con el nombre: " + nombre);
                }
                sucursal.setNombre(nombre);
            }
            sucursal.setDireccion(request.getDireccion());
            sucursal.setTelefono(request.getTelefono());

            if (request.getActiva() != null) {
                if (!request.getActiva() && Boolean.TRUE.equals(sucursal.getEsPrincipal())) {
                    throw new IllegalArgumentException("No se puede desactivar la sucursal principal");
                }
                sucursal.setActiva(request.getActiva());
            }
            return ok(sucursalRepository.save(sucursal));
        } catch (Exception e) {
            return error("Error al actualizar sucursal", e);
        }
    }

    @Override
    public ResponseDTO eliminarLogico(Long id) {
        try {
            exigirAdmin();
            Sucursal sucursal = sucursalRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Sucursal no encontrada con ID: " + id));
            if (Boolean.TRUE.equals(sucursal.getEsPrincipal())) {
                throw new IllegalArgumentException("No se puede desactivar la sucursal principal");
            }
            sucursal.setActiva(false);
            return ok(sucursalRepository.save(sucursal));
        } catch (Exception e) {
            return error("Error al desactivar sucursal", e);
        }
    }

    @Override
    public ResponseDTO obtenerAsignaciones(Long idUsuario) {
        try {
            exigirAdmin();
            if (!usuarioRepository.existsById(idUsuario)) {
                throw new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuario);
            }
            return ok(usuarioSucursalRepository.findByIdUsuario(idUsuario));
        } catch (Exception e) {
            return error("Error al consultar las sucursales del usuario", e);
        }
    }

    /** Reemplaza las sucursales asignadas a un usuario (solo ADMIN). */
    @Override
    @Transactional
    public ResponseDTO asignarSucursales(Long idUsuario, AsignarSucursalesRequestDTO request) {
        try {
            exigirAdmin();
            if (request == null || request.getIdsSucursal() == null) {
                throw new IllegalArgumentException("Debes indicar la lista de sucursales");
            }
            Usuario usuario = usuarioRepository.findById(idUsuario)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuario));

            Set<Long> nuevos = new LinkedHashSet<Long>(request.getIdsSucursal());
            if (nuevos.isEmpty() && !AccesoSucursalService.esAdmin(usuario)) {
                throw new IllegalArgumentException("Un usuario que no es administrador necesita al menos una sucursal");
            }

            List<SucursalDTO> resultado = new ArrayList<SucursalDTO>();
            for (Long idSucursal : nuevos) {
                Sucursal s = sucursalRepository.findById(idSucursal)
                        .orElseThrow(() -> new IllegalArgumentException("Sucursal no encontrada con ID: " + idSucursal));
                if (!Boolean.TRUE.equals(s.getActiva())) {
                    throw new IllegalArgumentException("La sucursal está inactiva: " + s.getNombre());
                }
                resultado.add(SucursalDTO.from(s));
            }

            Long predeterminada = request.getIdSucursalPredeterminada();
            if (predeterminada == null && !nuevos.isEmpty()) {
                predeterminada = nuevos.iterator().next();
            }
            if (predeterminada != null && !nuevos.contains(predeterminada)) {
                throw new IllegalArgumentException("La sucursal predeterminada debe estar en la lista asignada");
            }

            // Se compara contra lo existente (en vez de borrar todo y reinsertar) para
            // no chocar con la llave primaria dentro de la misma transacción.
            Set<Long> existentes = new HashSet<Long>();
            for (UsuarioSucursal actual : usuarioSucursalRepository.findByIdUsuario(idUsuario)) {
                existentes.add(actual.getIdSucursal());
                if (!nuevos.contains(actual.getIdSucursal())) {
                    usuarioSucursalRepository.delete(actual);
                } else {
                    actual.setEsPredeterminada(actual.getIdSucursal().equals(predeterminada));
                    usuarioSucursalRepository.save(actual);
                }
            }
            for (Long idSucursal : nuevos) {
                if (!existentes.contains(idSucursal)) {
                    UsuarioSucursal nueva = new UsuarioSucursal();
                    nueva.setIdUsuario(idUsuario);
                    nueva.setIdSucursal(idSucursal);
                    nueva.setEsPredeterminada(idSucursal.equals(predeterminada));
                    usuarioSucursalRepository.save(nueva);
                }
            }
            return ok(resultado);
        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return error("Error al asignar sucursales", e);
        }
    }
}
