package com.prueba.pruebatp.controller;


import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.PreguntaDTO;
import com.prueba.pruebatp.services.GestorDePreguntas;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * Busqueda, alta, modificacion y baja de preguntas
 * Casos de uso involucrados: CU20, CU21, CU22, CU23
 */
@RestController
@RequestMapping("/api/preguntas")
@Tag(name = "Preguntas", description = "Busqueda, alta, modificacion y baja de preguntas")
public class PreguntaController {

    private final GestorDePreguntas gestorDePreguntas;

    public PreguntaController(GestorDePreguntas gestorDePreguntas){
        this.gestorDePreguntas = gestorDePreguntas;
    }

    @GetMapping
    @Operation(
            summary = "Buscar preguntas",
            description = "Requiere al menos un criterio de búsqueda; si no se envía ninguno devuelve 400.")
    @ApiResponse(responseCode = "200", description = "Preguntas encontradas")
    @ApiResponse(responseCode = "400",
            description = "No se ingreso ningun criterio de busqueda o algun parametro es invalido",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public List<PreguntaDTO> buscar(
            @Parameter(description = "Codigo de la competencia")
            @RequestParam(name = "competencia", required = false) Integer codigoCompetencia,
            @Parameter(description = "Codigo del factor")
            @RequestParam(name = "factor", required = false) Integer codigoFactor,
            @Parameter(description = "Nombre de la pregunta")
            @RequestParam(name = "nombre", required = false) String nombre
    ){
        return gestorDePreguntas.buscarPreguntas(codigoCompetencia, codigoFactor, nombre);
    }

    /** Obtener una pregunta por id para cargar formulario de CU22*/
    @GetMapping("/{id}")
    @Operation(summary = "Obtener una pregunta por su id")
    @ApiResponse(responseCode = "200", description = "Pregunta encontrada")
    @ApiResponse(responseCode = "404",
            description = "No esiste o esta dada de baja", content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public PreguntaDTO obtener(@PathVariable("id") int id){
        return gestorDePreguntas.obtenerPregunta(id);
    }

}
