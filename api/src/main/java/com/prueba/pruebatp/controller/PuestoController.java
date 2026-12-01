package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.DTO.request.PuestoRequest;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDePuestos;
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
 * Endpoints de puestos.
 */
@RestController
@RequestMapping("/api/puestos")
@Tag(name = "Puestos", description = "Búsqueda, alta, modificación y baja de puestos")
public class PuestoController {

    private final GestorDePuestos gestorDePuestos;

    public PuestoController(GestorDePuestos gestorDePuestos) {
        this.gestorDePuestos = gestorDePuestos;
    }

    /**
     * Busca los puestos activos. Sin filtros devuelve todos.
     * @return los puestos que cumplen los filtros, con sus competencias
     */
    @GetMapping
    @Operation(summary = "Buscar puestos activos",
            description = "Los filtros son opcionales y buscan por coincidencia parcial, sin distinguir mayúsculas.")
    public List<PuestoDTO> buscar(
            @Parameter(description = "Parte del código") @RequestParam(name = "codigo", defaultValue = "") String codigo,
            @Parameter(description = "Parte del nombre") @RequestParam(name = "nombre", defaultValue = "") String nombre,
            @Parameter(description = "Parte de la empresa") @RequestParam(name = "empresa", defaultValue = "") String empresa) {
        return gestorDePuestos.buscarPuestosActivos(codigo, nombre, empresa);
    }

    /** Empresas con puestos activos, para el desplegable del alta. */
    @GetMapping("/empresas")
    @Operation(summary = "Empresas con puestos activos")
    public List<String> empresas() {
        return gestorDePuestos.obtenerEmpresas();
    }

    /**
     * @param datos     datos del puesto y sus competencias requeridas
     * @param idUsuario consultor logueado, que deja el interceptor
     * @return 201 con el puesto creado
     */
    @PostMapping
    @Operation(summary = "Alta de puesto")
    @ApiResponse(responseCode = "201", description = "Puesto creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o competencia dada de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Código repetido, o nombre repetido en la empresa",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<PuestoDTO> alta(@Valid @RequestBody PuestoRequest datos,
                                          @Parameter(hidden = true)
                                          @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        PuestoDTO creado = gestorDePuestos.altaPuesto(datos.codigo(), datos.nombre(), datos.descripcion(),
                datos.empresa(), datos.competenciasDTO(), idUsuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }


    /** Un puesto activo, para cargar el formulario de modificación. */
    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener un puesto por su código")
    @ApiResponse(responseCode = "200", description = "Puesto encontrado")
    @ApiResponse(responseCode = "404", description = "No existe o está dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public PuestoDTO obtener(@PathVariable("codigo") int codigo) {
        return gestorDePuestos.obtenerPuestoDTO(codigo);
    }

    /**
     * Modifica un puesto. El codigo sale de la ruta; el del cuerpo se ignora.
     * @param codigo    código del puesto
     * @param datos     nuevos datos
     * @param idUsuario consultor logueado
     * @return el puesto modificado
     */
    @PutMapping("/{codigo}")
    @Operation(summary = "Modificar puesto",
            description = "Si el puesto ya tiene cuestionarios, solo se pueden cambiar los puntajes mínimos de sus "
                    + "competencias, no agregar ni quitar competencias.")
    @ApiResponse(responseCode = "200", description = "Puesto modificado")
    @ApiResponse(responseCode = "404", description = "No existe o está dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Nombre repetido, o cambian las competencias y hay cuestionarios",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public PuestoDTO modificar(@PathVariable("codigo") int codigo, @Valid @RequestBody PuestoRequest datos,
                               @Parameter(hidden = true)
                               @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        return gestorDePuestos.modificarPuesto(codigo, datos.nombre(), datos.descripcion(), datos.empresa(),
                datos.competenciasDTO(), idUsuario);
    }

    /**
     * Baja logicca de un puesto.
     * @param codigo    código del puesto
     * @param idUsuario consultor logueado
     * @return 204 sin cuerpo
     */
    @DeleteMapping("/{codigo}")
    @Operation(summary = "Baja de puesto")
    @ApiResponse(responseCode = "204", description = "Puesto dado de baja")
    @ApiResponse(responseCode = "404", description = "No existe o ya estaba dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "409", description = "Tiene evaluaciones y no puede eliminarse",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<Void> baja(@PathVariable("codigo") int codigo,
                                     @Parameter(hidden = true)
                                     @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        gestorDePuestos.bajaPuesto(codigo, idUsuario);
        return ResponseEntity.noContent().build();
    }

}