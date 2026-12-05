package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.request.CompetenciaRequest;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDeCompetencias;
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

/** Búsqueda, alta, modificación y baja de competencias */
@RestController
@RequestMapping("/api/competencias")
@Tag(name = "Competencias", description = "Búsqueda, alta, modificación y baja de competencias (CU012, CU013)")
public class CompetenciaController {

    private final GestorDeCompetencias gestorDeCompetencias;

    public CompetenciaController(GestorDeCompetencias gestorDeCompetencias) {
        this.gestorDeCompetencias = gestorDeCompetencias;
    }

    @GetMapping
    @Operation(summary = "Buscar competencias activas",
            description = "Sin nombre devuelve todas; con nombre filtra por coincidencia parcial, "
                    + "sin distinguir mayúsculas.")
    public List<CompetenciaDTO> buscar(
            @Parameter(description = "Parte del nombre de la competencia")
            @RequestParam(name = "nombre", defaultValue = "") String nombre) {
        return gestorDeCompetencias.buscarCompetenciasActivas(nombre);
    }

    /** Una competencia activa, para cargar el formulario de modificación. */
    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener una competencia por su código")
    @ApiResponse(responseCode = "200", description = "Competencia encontrada")
    @ApiResponse(responseCode = "404", description = "No existe o está dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public CompetenciaDTO obtener(@PathVariable("codigo") int codigo) {
        return gestorDeCompetencias.obtenerCompetenciaDTO(codigo);
    }

    /**
     * @param datos     datos de la competencia
     * @param idUsuario consultor logueado, que deja el interceptor
     * @return 201 con la competencia creada
     */
    @PostMapping
    @Operation(summary = "Alta de competencia")
    @ApiResponse(responseCode = "201", description = "Competencia creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Código repetido, o nombre repetido entre las activas",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<CompetenciaDTO> alta(@Valid @RequestBody CompetenciaRequest datos,
                                               @Parameter(hidden = true)
                                               @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        CompetenciaDTO creada = gestorDeCompetencias.altaCompetencia(datos.codigo(), datos.nombre(),
                datos.descripcion(), datos.tipo(), idUsuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /** Modifica una competencia. El código sale de la ruta; el del cuerpo se ignora. */
    @PutMapping("/{codigo}")
    @Operation(summary = "Modificar competencia")
    @ApiResponse(responseCode = "200", description = "Competencia modificada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe o está dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Nombre repetido entre las activas",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public CompetenciaDTO modificar(@PathVariable("codigo") int codigo, @Valid @RequestBody CompetenciaRequest datos,
                                    @Parameter(hidden = true)
                                    @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        return gestorDeCompetencias.modificarCompetencia(codigo, datos.nombre(), datos.descripcion(), datos.tipo(),
                idUsuario);
    }

    /** Baja lógica de una competencia. */
    @DeleteMapping("/{codigo}")
    @Operation(summary = "Baja de competencia")
    @ApiResponse(responseCode = "204", description = "Competencia dada de baja")
    @ApiResponse(responseCode = "404", description = "No existe o ya estaba dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Tiene factores activos o la requiere un puesto activo",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<Void> baja(@PathVariable("codigo") int codigo,
                                     @Parameter(hidden = true)
                                     @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        gestorDeCompetencias.bajaCompetencia(codigo, idUsuario);
        return ResponseEntity.noContent().build();
    }
}
