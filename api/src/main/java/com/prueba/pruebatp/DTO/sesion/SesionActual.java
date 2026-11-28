package com.prueba.pruebatp.DTO.sesion;

import com.prueba.pruebatp.DTO.CandidatoDTO;
import com.prueba.pruebatp.DTO.UsuarioDTO;
import org.springframework.stereotype.Component;

/**
 * Quién está usando la aplicación.
 * las pantallas leen de acá el idUsuario / legajo y lo pasan como parámetro a los gestores.
 */
@Component
public class SesionActual {
    private UsuarioDTO usuarioLogueado;
    private CandidatoDTO candidatoLogueado;

    public UsuarioDTO getUsuarioLogueado() { return usuarioLogueado; }

    public void setUsuarioLogueado(UsuarioDTO usuario) { this.usuarioLogueado = usuario; }

    public CandidatoDTO getCandidatoLogueado() { return candidatoLogueado; }

    public void setCandidatoLogueado(CandidatoDTO candidato) { this.candidatoLogueado = candidato; }

    /** Iniciales del usuario logueado para el avatar de las pantallas ("--" si no hay sesión). */
    public String getInicialesUsuario() {
        if (usuarioLogueado == null) return "--";
        String n = usuarioLogueado.getNombre() == null || usuarioLogueado.getNombre().isEmpty()
                ? "" : usuarioLogueado.getNombre().substring(0, 1);
        String a = usuarioLogueado.getApellido() == null || usuarioLogueado.getApellido().isEmpty()
                ? "" : usuarioLogueado.getApellido().substring(0, 1);
        String iniciales = (n + a).toUpperCase();
        return iniciales.isEmpty() ? "--" : iniciales;
    }

    /** Iniciales del candidato logueado para el avatar ("--" si no hay sesión). */
    public String getInicialesCandidato() {
        if (candidatoLogueado == null) return "--";
        String n = candidatoLogueado.getNombre() == null || candidatoLogueado.getNombre().isEmpty()
                ? "" : candidatoLogueado.getNombre().substring(0, 1);
        String a = candidatoLogueado.getApellido() == null || candidatoLogueado.getApellido().isEmpty()
                ? "" : candidatoLogueado.getApellido().substring(0, 1);
        String iniciales = (n + a).toUpperCase();
        return iniciales.isEmpty() ? "--" : iniciales;
    }

    public void cerrarSesion() {
        this.usuarioLogueado = null;
        this.candidatoLogueado = null;
    }
}
