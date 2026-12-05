package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.EvaluacionDTO;
import com.prueba.pruebatp.DTO.OrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.PuestoOrdenMeritoDTO;
import com.prueba.pruebatp.DTO.request.OrdenDeMeritoRequest;
import com.prueba.pruebatp.services.GestorDeOrdenDeMerito;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Emitir Orden de Merito. Lo pensamos de la siguiente forma: el consultor busca el puesto, elige una o más de sus evaluaciones
 * y obtiene el ranking en JSON para mostrarlo en pantalla, o como página HTML imprimible.
 */
@RestController
@RequestMapping("/api/orden-de-merito")
@Tag(name = "Orden de mérito", description = "CU28: ranking de candidatos de un puesto")
public class OrdenDeMeritoController {

    private final GestorDeOrdenDeMerito gestorDeOrdenDeMerito;

    public OrdenDeMeritoController(GestorDeOrdenDeMerito gestorDeOrdenDeMerito) {
        this.gestorDeOrdenDeMerito = gestorDeOrdenDeMerito;
    }

    /** Puestos con sus candidatos y las evaluaciones que tienen cuestionarios completos */
    @GetMapping("/puestos")
    @Operation(summary = "Buscar puestos para el orden de mérito",
            description = "Los filtros son opcionales y buscan por coincidencia parcial. Incluye puestos sin evaluaciones.")
    public List<PuestoOrdenMeritoDTO> puestos(
            @Parameter(description = "Parte del código") @RequestParam(name = "codigo", defaultValue = "") String codigo,
            @Parameter(description = "Parte del nombre") @RequestParam(name = "nombre", defaultValue = "") String nombre,
            @Parameter(description = "Parte de la empresa") @RequestParam(name = "empresa", defaultValue = "") String empresa) {
        return gestorDeOrdenDeMerito.buscarPuestosParaOrdenMerito(codigo, nombre, empresa);
    }

    /** Evaluaciones del puesto, para elegir cuáles entran en el orden de mérito */
    @GetMapping("/puestos/{codigo}/evaluaciones")
    @Operation(summary = "Evaluaciones de un puesto")
    @ApiResponse(responseCode = "200", description = "Evaluaciones del puesto (puede ser una lista vacía)")
    @ApiResponse(responseCode = "404", description = "No existe el puesto",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public List<EvaluacionDTO> evaluaciones(@PathVariable("codigo") int codigoPuesto) {
        return gestorDeOrdenDeMerito.seleccionarEvaluaciones(codigoPuesto);
    }

    /**
     * Arma el orden de mérito para mostrarlo en pantalla. Es POST porque recibe la lista de evaluaciones elegidas
     * en el cuerpo; no guarda nada.
     */
    @PostMapping
    @Operation(summary = "Generar el orden de mérito (JSON)")
    @ApiResponse(responseCode = "200", description = "Orden de mérito generado")
    @ApiResponse(responseCode = "400", description = "Sin evaluaciones elegidas, o alguna es de otro puesto",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe el puesto o alguna evaluación",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public OrdenDeMeritoDTO generar(@Valid @RequestBody OrdenDeMeritoRequest datos) {
        return gestorDeOrdenDeMerito.generarOrdenDeMerito(datos.codigoPuesto(), datos.idsEvaluacion());
    }

    /**
     * El mismo orden de mérito como página HTML para imprimir: al abrirla, el navegador muestra el diálogo de
     * impresion, se vuelve a calcular en el servidor a partir de los ids.
     */
    @PostMapping("/imprimible")
    @Operation(summary = "Orden de mérito imprimible (HTML)",
            description = "Devuelve el archivo con Content-Disposition: attachment.")
    @ApiResponse(responseCode = "200", description = "Archivo HTML del orden de mérito",
            content = @Content(mediaType = "text/html"))
    @ApiResponse(responseCode = "400", description = "Sin evaluaciones elegidas, o alguna es de otro puesto",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe el puesto o alguna evaluación",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<byte[]> imprimible(@Valid @RequestBody OrdenDeMeritoRequest datos) {
        return Descargas.descargar(
                gestorDeOrdenDeMerito.emitirOrdenDeMerito(datos.codigoPuesto(), datos.idsEvaluacion()));
    }
}
