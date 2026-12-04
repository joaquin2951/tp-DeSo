package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.CandidatoEvaluadoDTO;
import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.FuncionEvaluadaDTO;
import com.prueba.pruebatp.DTO.ReporteComparativoDTO;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDeReporte;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Emitir Reporte Comparativo. El consultor elige un puesto con candidatos evaluados, después un
 * candidato, y obtiene el reporte 
*/
@RestController
@RequestMapping("/api/reportes/comparativo")
@Tag(name = "Reporte comparativo", description = "Comparación entre lo requerido por la función y lo "
        + "obtenido por el candidato")
public class ReporteController {

    private final GestorDeReporte gestorDeReporte;

    public ReporteController(GestorDeReporte gestorDeReporte) {
        this.gestorDeReporte = gestorDeReporte;
    }

    /** Puesto que tienen al menos un candidato con el cuestionario COMPLETO. */
    @GetMapping("/funciones")
    @Operation(summary = "Funciones con candidatos evaluados",
            description = "Los filtros son opcionales y buscan por coincidencia parcial, sin distinguir mayúsculas.")
    public List<FuncionEvaluadaDTO> funciones(
            @Parameter(description = "Parte del nombre de la función") @RequestParam(name = "nombre", defaultValue = "") String nombre,
            @Parameter(description = "Parte de la empresa") @RequestParam(name = "empresa", defaultValue = "") String empresa) {
        return gestorDeReporte.buscarFuncionesConCandidatosEvaluados(nombre, empresa);
    }

    /** Candidatos con el cuestionario COMPLETO para la función. Cada uno trae el idCuestionario a comparar. */
    @GetMapping("/funciones/{codigoPuesto}/candidatos")
    @Operation(summary = "Candidatos evaluados de una función")
    public List<CandidatoEvaluadoDTO> candidatos(@PathVariable("codigoPuesto") int codigoPuesto) {
        return gestorDeReporte.obtenerCandidatosEvaluados(codigoPuesto);
    }

    /** Datos del reporte, para mostrarlo en pantalla. */
    @GetMapping("/{idCuestionario}")
    @Operation(summary = "Reporte comparativo de un candidato (JSON)")
    @ApiResponse(responseCode = "200", description = "Reporte generado")
    @ApiResponse(responseCode = "400", description = "El cuestionario no está completo",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe el cuestionario",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ReporteComparativoDTO reporte(@PathVariable("idCuestionario") int idCuestionario,
                                         @Parameter(hidden = true)
                                         @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        return gestorDeReporte.generarReporteComparativo(idCuestionario, idUsuario);
    }

    
    @GetMapping(value = "/{idCuestionario}/archivo")
    @Operation(summary = "Reporte comparativo imprimible (HTML)",
            description = "Devuelve el archivo con Content-Disposition: attachment.")
    @ApiResponse(responseCode = "200", description = "Archivo HTML del reporte",
            content = @Content(mediaType = "text/html"))
    @ApiResponse(responseCode = "400", description = "El cuestionario no está completo",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe el cuestionario",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<byte[]> archivo(@PathVariable("idCuestionario") int idCuestionario,
                                          @Parameter(hidden = true)
                                          @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario) {
        return Descargas.descargar(gestorDeReporte.emitirReporteComparativo(idCuestionario, idUsuario));
    }
}
