package com.prueba.pruebatp.seguridad;

import com.prueba.pruebatp.enums.TipoDeLogueo;
import com.prueba.pruebatp.exception.AccesoDenegadoException;
import com.prueba.pruebatp.exception.NoAutenticadoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Se ejecuta antes de cada pedido a {@code /api/**} (salvo el login) y decide si puede seguir hasta el controller.
 * <ol>
 *     <li>Exige el encabezado {@code Authorization: Bearer <token>} con un token válido.</li>
 *     <li>Controla el rol: {@code /api/cuestionario/**} es solo para candidatos; el resto, solo para consultores.</li>
 *     <li>Deja los datos del usuario como atributos del pedido, para que los controllers los reciban con
 *     {@code @RequestAttribute}.</li>
 * </ol>
 * Las excepciones que lanza las convierte en respuestas 401 o 403 el {@code ManejadorGlobalDeExcepciones}.
 */
@Component
public class InterceptorDeAutenticacion implements HandlerInterceptor {

    /** idUsuario del consultor: {@code @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario}. */
    public static final String ID_USUARIO = "idUsuario";
    /** Legajo del candidato. */
    public static final String LEGAJO = "legajo";
    /** Cuestionario con el que ingresó el candidato. */
    public static final String ID_CUESTIONARIO = "idCuestionario";
    /** Todos los datos de la sesión ({@link DatosDeSesion}), por si un controller necesita más que el id. */
    public static final String SESION = "sesion";

    private static final String PREFIJO_BEARER = "Bearer ";
    private static final String RUTA_CANDIDATO = "/api/cuestionario";

    private final JwtServicio jwtServicio;

    public InterceptorDeAutenticacion(JwtServicio jwtServicio) {
        this.jwtServicio = jwtServicio;
    }

    @Override
    public boolean preHandle(HttpServletRequest pedido, HttpServletResponse respuesta, Object handler) {
        if (HttpMethod.OPTIONS.matches(pedido.getMethod())) {
            return true;
        }

        String encabezado = pedido.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado == null || !encabezado.startsWith(PREFIJO_BEARER)) {
            throw new NoAutenticadoException("Debe iniciar sesión para usar esta función.");
        }
        DatosDeSesion sesion = jwtServicio.validar(encabezado.substring(PREFIJO_BEARER.length()).trim());

        TipoDeLogueo rolRequerido = esRutaDeCandidato(pedido) ? TipoDeLogueo.CANDIDATO : TipoDeLogueo.CONSULTOR;
        if (sesion.rol() != rolRequerido) {
            throw new AccesoDenegadoException("No tiene permiso para usar esta función.");
        }

        pedido.setAttribute(SESION, sesion);
        if (sesion.rol() == TipoDeLogueo.CONSULTOR) {
            pedido.setAttribute(ID_USUARIO, sesion.id());
        } else {
            pedido.setAttribute(LEGAJO, sesion.id());
            pedido.setAttribute(ID_CUESTIONARIO, sesion.idCuestionario());
        }
        return true;
    }

    private boolean esRutaDeCandidato(HttpServletRequest pedido) {
        String ruta = pedido.getRequestURI().substring(pedido.getContextPath().length());
        return ruta.equals(RUTA_CANDIDATO) || ruta.startsWith(RUTA_CANDIDATO + "/");
    }
}
