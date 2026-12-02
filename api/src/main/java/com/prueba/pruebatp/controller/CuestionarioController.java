package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.BloqueCuestionarioDTO;
import com.prueba.pruebatp.DTO.CuestionarioDTO;
import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.ResultadoGuardadoBloqueDTO;
import com.prueba.pruebatp.DTO.request.RespuestasBloqueRequest;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDeCuestionario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Completar cuestionario. Solo para candidatos: el interceptor rechaza a los consultores con 403.
 * <p>
 * Ningún endpoint recibe el id del cuestionario ni el legajo: salen del token, que se firmo en el login. Así un
 * candidato no puede responder el cuestionario de otro.
 */
@RestController
@RequestMapping("/api/cuestionario")
@Tag(name = "Cuestionario", description = "Completar cuestionario. Usar el token de un login de candidato.")
public class CuestionarioController {

    private final GestorDeCuestionario gestorDeCuestionario;

    public CuestionarioController(GestorDeCuestionario gestorDeCuestionario) {
        this.gestorDeCuestionario = gestorDeCuestionario;
    }

    /**
     * Ingreso a la pantalla de instrucciones. Registra el acceso o, si se venció el tiempo, cierra el cuestionario.
     * @param legajo candidato logueado, que deja el interceptor
     * @return estado del cuestionario, tiempo restante e instrucciones
     */
    @PostMapping("/ingreso")
    @Operation(summary = "Ingresar al cuestionario",
            description = "Suma un acceso. Si el tiempo ya venció, el cuestionario pasa a INCOMPLETO o SIN_CONTESTAR "
                    + "y se devuelve con ese estado.")
    @ApiResponse(responseCode = "200", description = "Cuestionario del candidato")
    @ApiResponse(responseCode = "409", description = "El candidato no tiene un cuestionario activo",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public CuestionarioDTO ingresar(@Parameter(hidden = true)
                                    @RequestAttribute(InterceptorDeAutenticacion.LEGAJO) int legajo) {
        return gestorDeCuestionario.obtenerCuestionarioActivo(legajo);
    }

    /**
     * Comienza el cuestionario (la primera vez arma los bloques) o lo retoma donde quedo
     * @param idCuestionario cuestionario del token
     * @return 200 con el primer bloque sin responder, o 204 si ya estaban todos respondidos y se cerró
     */
    @PostMapping("/inicio")
    @Operation(summary = "Comenzar o retomar el cuestionario")
    @ApiResponse(responseCode = "200", description = "Primer bloque sin responder")
    @ApiResponse(responseCode = "204", description = "Ya estaban todos los bloques respondidos: se finalizó")
    @ApiResponse(responseCode = "409", description = "El cuestionario ya terminó",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<BloqueCuestionarioDTO> iniciar(
            @Parameter(hidden = true)
            @RequestAttribute(InterceptorDeAutenticacion.ID_CUESTIONARIO) int idCuestionario) {
        BloqueCuestionarioDTO bloque = gestorDeCuestionario.iniciarCuestionario(idCuestionario);
        return bloque == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(bloque);
    }

    /**
     * Guarda las respuestas de un bloque. Si falta responder alguna, no guarda nada y devuelve
     * {@code preguntasSinResponder = true}.
     *
     * @param nroBloque      número del bloque, como viene en {@code BloqueCuestionarioDTO}
     * @param datos          opción elegida para cada pregunta
     * @param idCuestionario cuestionario del token
     * @return si quedaron preguntas sin responder y el siguiente bloque ({@code null} si era el último)
     */
    @PostMapping("/bloques/{nro}/respuestas")
    @Operation(summary = "Responder un bloque",
            description = "Si siguienteBloque viene en null, era el último: llamar a /finalizacion.")
    @ApiResponse(responseCode = "200", description = "Resultado del guardado")
    @ApiResponse(responseCode = "400", description = "Una pregunta no es del bloque o una opción no es de la pregunta",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe el bloque",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResultadoGuardadoBloqueDTO responderBloque(
            @PathVariable("nro") int nroBloque,
            @Valid @RequestBody RespuestasBloqueRequest datos,
            @Parameter(hidden = true)
            @RequestAttribute(InterceptorDeAutenticacion.ID_CUESTIONARIO) int idCuestionario) {
        return gestorDeCuestionario.guardarRespuestasBloque(idCuestionario, nroBloque, datos.respuestasDTO());
    }

    /**
     * Cierra el cuestionario:COMPLETO si se respondieron todos los bloques; si no,
     * INCOMPLETO. Se llama después del último bloque o cuando el reloj llega a cero
     * @param idCuestionario cuestionario del token
     * @return 204 sin cuerpo
     */
    @PostMapping("/finalizacion")
    @Operation(summary = "Finalizar el cuestionario")
    @ApiResponse(responseCode = "204", description = "Cuestionario cerrado")
    public ResponseEntity<Void> finalizar(@Parameter(hidden = true)
                                          @RequestAttribute(InterceptorDeAutenticacion.ID_CUESTIONARIO)
                                          int idCuestionario) {
        gestorDeCuestionario.finalizarCuestionario(idCuestionario);
        return ResponseEntity.noContent().build();
    }
}
