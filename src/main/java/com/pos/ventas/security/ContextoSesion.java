package com.pos.ventas.security;

/**
 * Acceso a la sesión de la petición actual (una por hilo).
 * Lo llena JwtInterceptor antes de llegar al controlador y lo limpia al terminar.
 *
 * Uso en los servicios:
 *   Long idSucursal = ContextoSesion.idSucursal();   // sucursal validada por el back
 *   Long idUsuario  = ContextoSesion.idUsuario();    // del token (puede ser null sin token)
 */
public final class ContextoSesion {

    private static final ThreadLocal<SesionActual> ACTUAL = new ThreadLocal<SesionActual>();

    private ContextoSesion() {
    }

    static void establecer(SesionActual sesion) {
        ACTUAL.set(sesion);
    }

    static void limpiar() {
        ACTUAL.remove();
    }

    public static SesionActual actual() {
        return ACTUAL.get();
    }

    /** Sucursal en la que opera la petición. Lanza error si no hay sesión. */
    public static Long idSucursal() {
        SesionActual s = ACTUAL.get();
        if (s == null || s.getIdSucursal() == null) {
            throw new IllegalStateException("No hay una sucursal activa en la sesión");
        }
        return s.getIdSucursal();
    }

    /** Usuario del token, o null si la petición no trae token (modo compatibilidad). */
    public static Long idUsuario() {
        SesionActual s = ACTUAL.get();
        return s == null ? null : s.getIdUsuario();
    }

    public static String rol() {
        SesionActual s = ACTUAL.get();
        return s == null ? null : s.getRol();
    }

    public static boolean autenticado() {
        return idUsuario() != null;
    }

    public static boolean esAdmin() {
        return "ADMIN".equalsIgnoreCase(rol());
    }
}
