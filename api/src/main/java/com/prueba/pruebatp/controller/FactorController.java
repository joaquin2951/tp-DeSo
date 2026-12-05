package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.FactorDTO;
import com.prueba.pruebatp.DTO.request.FactorRequest;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDeFactores;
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
 * Búsqueda, alta, modificación y baja de factores
*/
@RestController
@RequestMapping("/api/factores")
@Tag(name = "Factores", description = "Búsqueda, alta, modificación y baja de factores de una competencia")
public class FactorController {

    private final GestorDeFactores gestorDeFactores;

    public FactorController(GestorDeFactores gestorDeFactores) {
        this.gestorDeFactores = gestorDeFactores;
    }

    /** Factores activos de competencias activas, ordenados. */
    @GetMapping
    @Operation(summary = "Buscar factores activos",
            description = "Los filtros son opcionales: sin parámetros (o en 0) devuelve todos.")
    public List<FactorDTO> buscar(
            @Parameter(description = "Código de la competencia")
            @RequestParam(name = "competencia", defaultValue = "0") int codigoCompetencia,
            @Parameter(description = "Código del factor")
            @RequestParam(name = "codigo", defaultValue = "0") int codigoFactor) {
        return gestorDeFactores.buscarFactoresActivos(codigoCompetencia, codigoFactor);
    }

    /**
     * Números de orden que se pueden elegir en el formulario: en un alta hay uno más que los factores activos de
     * la competencia (el nuevo puede ir al final); en una modificación, tantos como factores activos.
     */
    @GetMapping("/ordenes")
    @Operation(summary = "Números de orden disponibles en una competencia")
    public List<Integer> ordenesPosibles(
            @Parameter(description = "Código de la competencia", required = true)
            @RequestParam(name = "competencia") int codigoCompetencia,
            @Parameter(description = "true para un alta, false para una modificación")
            @RequestParam(name = "alta", defaultValue = "true") boolean esAlta) {
        return gestorDeFactores.obtenerOrdenesPosibles(codigoCompetencia, esAlta);
    }

    /** Un factor activo, para cargar el formulario de modificación. */
    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener un factor por su código")
    @ApiResponse(responseCode = "200", description = "Factor encontrado")
    @ApiResponse(responseCode = "404", description = "No existe o está dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public FactorDTO obtener(@PathVariable("codigo") int codigo) {
        return gestorDeFactores.obtenerFactorDTO(codigo);
    }

    /**
     * @param datos     datos del factor, su competencia y el número de orden elegido
     * @param idUsuario consultor logueado, que deja el interceptor
     * @return 201 con el factor creado
     */
    @PostMapping
    @Operation(summary = "Alta de factor")
    @ApiResponse(responseCode = "201", description = "Factor creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, competencia dada de baja u orden fuera de rango",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe la competencia",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Código repetido, o nombre repetido en la competencia",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<FactorDTO> alta(@Valid @RequestBody FactorRequest datos,
                                          @Parameter(hidden = true)
                                          @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        FactorDTO creado = gestorDeFactores.altaFactor(datos.codigo(), datos.nombre(), datos.descripcion(),
                datos.codigoCompetencia(), datos.nroOrden(), idUsuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Modifica un factor. El código sale de la ruta. La competencia no se puede cambiar: el
     * {@code codigoCompetencia} del cuerpo se ignora.
     */
    @PutMapping("/{codigo}")
    @Operation(summary = "Modificar factor",
            description = "No cambia la competencia del factor. Si cambia el número de orden, se renumeran los demás.")
    @ApiResponse(responseCode = "200", description = "Factor modificado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos u orden fuera de rango",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe o está dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Nombre repetido en la competencia",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public FactorDTO modificar(@PathVariable("codigo") int codigo, @Valid @RequestBody FactorRequest datos,
                               @Parameter(hidden = true)
                               @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        return gestorDeFactores.modificarFactor(codigo, datos.nombre(), datos.descripcion(), datos.nroOrden(),
                idUsuario);
    }

    /** Baja lógica del factor y de sus preguntas activas. Renumera los factores que quedan. */
    @DeleteMapping("/{codigo}")
    @Operation(summary = "Baja de factor", description = "También da de baja sus preguntas activas.")
    @ApiResponse(responseCode = "204", description = "Factor dado de baja")
    @ApiResponse(responseCode = "404", description = "No existe o ya estaba dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<Void> baja(@PathVariable("codigo") int codigo,
                                     @Parameter(hidden = true)
                                     @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        gestorDeFactores.bajaFactor(codigo, idUsuario);
        return ResponseEntity.noContent().build();
    }
}
