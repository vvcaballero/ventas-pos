package com.pos.ventas.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pos.ventas.dto.ResponseDTO;
import com.pos.ventas.entity.Sucursal;
import com.pos.ventas.entity.Usuario;
import com.pos.ventas.repository.SucursalRepository;
import com.pos.ventas.repository.UsuarioRepository;
import com.pos.ventas.service.AccesoSucursalService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Valida el token en cada petición a /api/** (menos login, clave pública y versión) y
 * comprueba en la base de datos que el usuario siga activo y tenga acceso a la
 * sucursal activa del token. No confía solo en lo que diga el token ni en lo que mande Angular.
 *
 * pos.seguridad.obligatoria=false (por defecto): MODO COMPATIBILIDAD
 *   - Sin token: se deja pasar y la sucursal será la principal (la app sigue como hoy).
 *   - Con token: se valida estrictamente.
 * pos.seguridad.obligatoria=true: toda petición protegida exige token válido.
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private SucursalRepository sucursalRepository;
    @Autowired
    private AccesoSucursalService accesoService;
    @Autowired
    private ObjectMapper objectMapper;

    @Value("${pos.seguridad.obligatoria:false}")
    private boolean obligatoria;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        // Las peticiones OPTIONS (preflight de CORS) no llevan token
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String header = request.getHeader("Authorization");
        boolean hayToken = header != null && header.startsWith("Bearer ");

        if (!hayToken) {
            if (obligatoria) {
                return rechazar(response, 401, "Debes iniciar sesión");
            }
            Long idPrincipal = sucursalRepository.findFirstByEsPrincipalTrueOrderByIdAsc()
                    .map(Sucursal::getId)
                    .orElse(null);
            ContextoSesion.establecer(new SesionActual(null, null, null, idPrincipal));
            return true;
        }

        Claims claims;
        try {
            claims = jwtUtil.validarToken(header.substring(7).trim());
        } catch (JwtException | IllegalArgumentException e) {
            return rechazar(response, 401, "Sesión inválida o expirada");
        }

        Number nIdUsuario = claims.get("idUsuario", Number.class);
        if (nIdUsuario == null) {
            return rechazar(response, 401, "Sesión inválida");
        }

        Usuario usuario = usuarioRepository.findById(nIdUsuario.longValue()).orElse(null);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getActivo())) {
            return rechazar(response, 401, "El usuario no existe o está inactivo");
        }

        // Tokens emitidos antes de esta versión no traen idSucursal: se usa la predeterminada
        Number nIdSucursal = claims.get("idSucursal", Number.class);
        Long idSucursal;
        if (nIdSucursal != null) {
            idSucursal = nIdSucursal.longValue();
        } else {
            idSucursal = accesoService.sucursalPredeterminada(usuario, accesoService.sucursalesDeUsuario(usuario));
        }

        if (!accesoService.puedeOperar(usuario, idSucursal)) {
            return rechazar(response, 403, "No tienes acceso a la sucursal activa");
        }

        // El rol se toma de la base de datos (no del token) para reflejar cambios al instante
        ContextoSesion.establecer(new SesionActual(
                usuario.getIdUsuario(), usuario.getUsername(), usuario.getRol(), idSucursal));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        ContextoSesion.limpiar();
    }

    private boolean rechazar(HttpServletResponse response, int status, String mensaje) throws Exception {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(new ResponseDTO(mensaje, null)));
        return false;
    }
}
