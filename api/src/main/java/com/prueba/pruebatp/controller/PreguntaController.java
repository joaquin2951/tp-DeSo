package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.PreguntaDTO;
import com.prueba.pruebatp.DTO.request.AltaPreguntaRequest;
import com.prueba.pruebatp.DTO.request.ModificarPreguntaRequest;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDePreguntas;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Gestionar preguntas
*/
@RestController
@RequestMapping("/api/preguntas")
@Tag(name = "Preguntas", description = "Búsqueda, alta, modificación y baja de preguntas")
public class PreguntaController {

    private final GestorDePreguntas gestorDePreguntas;

    public PreguntaController(GestorDePreguntas gestorDePreguntas) {
        this.gestorDePreguntas = gestorDePreguntas;
    }

    
    @GetMapping
    @Operation(summary = "Buscar preguntas activas",
            description = "Hace falta al menos un criterio. El nombre busca por coincidencia parcial.")
    @ApiResponse(responseCode = "200", description = "Preguntas encontradas (puede ser una lista vacía)")
    @ApiResponse(responseCode = "400", description = "No se indicó ningún criterio de búsqueda",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public List<PreguntaDTO> buscar(
            @Parameter(description = "Código de la competencia") @RequestParam(name = "competencia", required = false) Integer codigoCompetencia,
            @Parameter(description = "Código del factor") @RequestParam(name = "factor", required = false) Integer codigoFactor,
            @Parameter(description = "Parte del nombre") @RequestParam(name = "nombre", defaultValue = "") String nombre) {
        return gestorDePreguntas.buscarPreguntas(codigoCompetencia, codigoFactor, nombre);
    }

    /** pregunta activa con sus ponderaciones */
    @GetMapping("/{id}")
    @Operation(summary = "Obtener una pregunta por su id")
    @ApiResponse(responseCode = "200", description = "Pregunta encontrada, con sus ponderaciones")
    @ApiResponse(responseCode = "404", description = "No existe o está dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public PreguntaDTO obtener(@PathVariable("id") int idPregunta) {
        return gestorDePreguntas.obtenerPregunta(idPregunta);
    }

    /**
     * @param datos     datos de la pregunta, su factor, la opción de respuesta y la ponderación de cada ítem
     * @param idUsuario consultor logueado, que deja el interceptor
     * @return 201 con la pregunta creada
     */
    @PostMapping
    @Operation(summary = "Alta de pregunta")
    @ApiResponse(responseCode = "201", description = "Pregunta creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, ponderaciones que no suman 10, o factor u "
            + "opción de respuesta dados de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe el factor o la opción de respuesta",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Ya hay una pregunta con ese nombre o ese texto en el factor",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<PreguntaDTO> alta(@Valid @RequestBody AltaPreguntaRequest datos,
                                            @Parameter(hidden = true)
                                            @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        PreguntaDTO creada = gestorDePreguntas.altaPregunta(datos.nombre(), datos.pregunta(), datos.descripcion(),
                datos.codigoFactor(), datos.idOpcionDeRespuesta(), datos.ponderacionesDTO(), idUsuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Modifica una pregunta
     */
    @PutMapping("/{id}")
    @Operation(summary = "Modificar pregunta", description = "El factor no se puede cambiar.")
    @ApiResponse(responseCode = "200", description = "Pregunta modificada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, ponderaciones que no suman 10, u opción de "
            + "respuesta nueva dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe la pregunta o la opción de respuesta",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Otra pregunta del factor ya tiene ese nombre o ese texto",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public PreguntaDTO modificar(@PathVariable("id") int idPregunta, @Valid @RequestBody ModificarPreguntaRequest datos,
                                 @Parameter(hidden = true)
                                 @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        return gestorDePreguntas.modificarPregunta(idPregunta, datos.nombre(), datos.pregunta(), datos.descripcion(),
                datos.idOpcionDeRespuesta(), datos.ponderacionesDTO(), idUsuario);
    }

    /** Baja logica */
    @DeleteMapping("/{id}")
    @Operation(summary = "Baja de pregunta")
    @ApiResponse(responseCode = "204", description = "Pregunta dada de baja")
    @ApiResponse(responseCode = "404", description = "No existe o ya estaba dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<Void> baja(@PathVariable("id") int idPregunta,
                                     @Parameter(hidden = true)
                                     @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        gestorDePreguntas.bajaPregunta(idPregunta, idUsuario);
        return ResponseEntity.noContent().build();
    }
}
