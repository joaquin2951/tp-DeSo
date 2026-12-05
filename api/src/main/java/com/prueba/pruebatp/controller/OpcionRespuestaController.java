package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.OpcionDeRespuestaDTO;
import com.prueba.pruebatp.DTO.request.OpcionDeRespuestaRequest;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorOpcionesDeRespuestas;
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
 * Búsqueda, alta, modificación y baja de opciones de respuesta
 */
@RestController
@RequestMapping("/api/opciones-respuesta")
@Tag(name = "Opciones de respuesta", description = "Búsqueda, alta, modificación y baja de opciones de respuesta")
public class OpcionRespuestaController {

    private final GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas;

    public OpcionRespuestaController(GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas) {
        this.gestorOpcionesDeRespuestas = gestorOpcionesDeRespuestas;
    }

    /**
     * Opciones de respuesta activas con sus ítems. También alimenta el desplegable del formulario de preguntas.
     */
    @GetMapping
    @Operation(summary = "Buscar opciones de respuesta activas",
            description = "Sin nombre devuelve todas; con nombre filtra por coincidencia parcial. Cada una trae sus "
                    + "ítems ordenados, cuántas preguntas activas la usan y si sus ítems se pueden reordenar.")
    public List<OpcionDeRespuestaDTO> buscar(
            @Parameter(description = "Parte del nombre") @RequestParam(name = "nombre", defaultValue = "") String nombre) {
        return gestorOpcionesDeRespuestas.buscarOpcionesActivas(nombre);
    }

    /** Una opción de respuesta activa, para cargar el formulario de modificación. */
    @GetMapping("/{id}")
    @Operation(summary = "Obtener una opción de respuesta por su id")
    @ApiResponse(responseCode = "200", description = "Opción de respuesta encontrada")
    @ApiResponse(responseCode = "404", description = "No existe o está dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public OpcionDeRespuestaDTO obtener(@PathVariable("id") int idOpcionDeRespuesta) {
        return gestorOpcionesDeRespuestas.obtenerOpcionDTO(idOpcionDeRespuesta);
    }

    /**
     * @param datos     nombre, descripción e ítems; el orden de los ítems es el de la lista
     * @param idUsuario consultor logueado, que deja el interceptor
     * @return 201 con la opción de respuesta creada
     */
    @PostMapping
    @Operation(summary = "Alta de opción de respuesta")
    @ApiResponse(responseCode = "201", description = "Opción de respuesta creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos: menos de 2 ítems, ítem sin descripción o repetido",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Ya existe una opción de respuesta con ese nombre",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<OpcionDeRespuestaDTO> alta(@Valid @RequestBody OpcionDeRespuestaRequest datos,
                                                     @Parameter(hidden = true)
                                                     @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        OpcionDeRespuestaDTO creada = gestorOpcionesDeRespuestas.altaOpcion(datos.nombre(), datos.descripcion(),
                datos.itemsDTO(), idUsuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Modifica la descripción y los ítems. El nombre no se puede cambiar (el del cuerpo se ignora). Los ítems
     * existentes van con su idItemOpcion; no se pueden agregar ni quitar, y si alguna pregunta usa la opción
     * tampoco se pueden reordenar.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Modificar opción de respuesta",
            description = "No cambia el nombre. Los ítems llevan su idItemOpcion; el orden es el de la lista.")
    @ApiResponse(responseCode = "200", description = "Opción de respuesta modificada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, o se agregaron o quitaron ítems",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe o está dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "La usan preguntas y se intentó reordenar los ítems",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public OpcionDeRespuestaDTO modificar(@PathVariable("id") int idOpcionDeRespuesta,
                                          @Valid @RequestBody OpcionDeRespuestaRequest datos,
                                          @Parameter(hidden = true)
                                          @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        return gestorOpcionesDeRespuestas.modificarOpcion(idOpcionDeRespuesta, datos.descripcion(), datos.itemsDTO(),
                idUsuario);
    }

    /** Baja lógica: deja de ofrecerse para preguntas nuevas. */
    @DeleteMapping("/{id}")
    @Operation(summary = "Baja de opción de respuesta")
    @ApiResponse(responseCode = "204", description = "Opción de respuesta dada de baja")
    @ApiResponse(responseCode = "404", description = "No existe o ya estaba dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "La usan preguntas activas",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<Void> baja(@PathVariable("id") int idOpcionDeRespuesta,
                                     @Parameter(hidden = true)
                                     @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        gestorOpcionesDeRespuestas.bajaOpcion(idOpcionDeRespuesta, idUsuario);
        return ResponseEntity.noContent().build();
    }
}
