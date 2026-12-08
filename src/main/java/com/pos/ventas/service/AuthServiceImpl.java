package com.pos.ventas.service;

import com.pos.ventas.dto.LoginRequestDTO;
import com.pos.ventas.dto.LoginResponseDTO;
import com.pos.ventas.dto.ResponseDTO;
import com.pos.ventas.dto.SucursalDTO;
import com.pos.ventas.entity.Sucursal;
import com.pos.ventas.entity.Usuario;
import com.pos.ventas.repository.UsuarioRepository;
import com.pos.ventas.security.ContextoSesion;
import com.pos.ventas.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AccesoSucursalService accesoService;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private ResponseDTO respuesta(String mensaje, Object body) {
        ResponseDTO response = new ResponseDTO();
        response.setMensaje(mensaje);
        response.setBody(body);
        return response;
    }

    @Override
    public ResponseDTO login(LoginRequestDTO request) {

        if (request == null
                || request.getUsername() == null || request.getUsername().trim().isEmpty()
                || request.getPassword() == null || request.getPassword().isEmpty()) {
            return respuesta("Usuario y contraseña son obligatorios", null);
        }

        // 1. Buscar al usuario por username
        Optional<Usuario> optUsuario = usuarioRepository.findByUsername(request.getUsername().trim());

        // 2. Validar contraseña (mismo mensaje si no existe o si la contraseña falla,
        //    para no revelar qué usuarios existen)
        if (!optUsuario.isPresent()
                || !passwordEncoder.matches(request.getPassword(), optUsuario.get().getPassword())) {
            return respuesta("Usuario o contraseña incorrectos", null);
        }

        Usuario usuario = optUsuario.get();

        // 3. Verificar que esté activo
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            return respuesta("El usuario está inactivo", null);
        }

        // 4. Sucursales a las que puede entrar y sucursal con la que inicia
        List<Sucursal> sucursales = accesoService.sucursalesDeUsuario(usuario);
        if (sucursales.isEmpty()) {
            return respuesta("El usuario no tiene sucursales asignadas. Contacta al administrador", null);
        }
        Long idSucursalActiva = accesoService.sucursalPredeterminada(usuario, sucursales);

        // 5. Devolver datos + token (con la sucursal activa dentro)
        return respuesta("Inicio de sesión exitoso", armarRespuesta(usuario, idSucursalActiva, sucursales));
    }

    @Override
    public ResponseDTO cambiarSucursal(Long idSucursal) {

        Long idUsuario = ContextoSesion.idUsuario();
        if (idUsuario == null) {
            return respuesta("Debes iniciar sesión para cambiar de sucursal", null);
        }
        if (idSucursal == null) {
            return respuesta("La sucursal es obligatoria", null);
        }

        Optional<Usuario> optUsuario = usuarioRepository.findById(idUsuario);
        if (!optUsuario.isPresent() || !Boolean.TRUE.equals(optUsuario.get().getActivo())) {
            return respuesta("El usuario no existe o está inactivo", null);
        }

        Usuario usuario = optUsuario.get();

        // El back decide: no basta con que Angular mande el id
        if (!accesoService.puedeOperar(usuario, idSucursal)) {
            return respuesta("No tienes acceso a esa sucursal", null);
        }

        List<Sucursal> sucursales = accesoService.sucursalesDeUsuario(usuario);
        return respuesta("Sucursal cambiada correctamente", armarRespuesta(usuario, idSucursal, sucursales));
    }

    private LoginResponseDTO armarRespuesta(Usuario usuario, Long idSucursalActiva, List<Sucursal> sucursales) {
        List<SucursalDTO> lista = new ArrayList<SucursalDTO>();
        for (Sucursal s : sucursales) {
            lista.add(SucursalDTO.from(s));
        }
        return new LoginResponseDTO(
                usuario.getIdUsuario(),
                usuario.getNombre(),
                usuario.getUsername(),
                usuario.getRol(),
                jwtUtil.generarToken(usuario, idSucursalActiva),
                idSucursalActiva,
                lista);
    }
}
