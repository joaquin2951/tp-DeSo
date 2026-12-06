package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.*;
import com.prueba.pruebatp.DTO.request.AltaEvaluacionRequest;
import com.prueba.pruebatp.DTO.request.SeleccionCandidatosRequest;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDeEvaluaciones;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evaluaciones")
@Tag(name = "Evaluaciones",
        description = "Todas las operaciones relacionadas al CU25")
public class EvaluacionController {

    private final GestorDeEvaluaciones gestorDeEvaluaciones;

    public EvaluacionController(GestorDeEvaluaciones gestorDeEvaluaciones) {
        this.gestorDeEvaluaciones = gestorDeEvaluaciones;
    }

    @GetMapping("/candidatos")
    @Operation(summary = "Buscar candidatos")
    public List<CandidatoDTO> buscar(
            @Parameter(description = "Nombre del candidato")
            @RequestParam(name = "nombre", defaultValue = "") String nombre,
            @Parameter(description = "Apellido del candidato")
            @RequestParam(name = "apellido", defaultValue = "") String apellido,
            @Parameter(description = "Numero del candidato")
            @RequestParam(name = "nroCandidato", defaultValue = "") String nroCandidato
    ){
        return gestorDeEvaluaciones.buscarCandidatosParaEvaluar(nombre, apellido, nroCandidato);
    }

    @PostMapping("/candidatos/con-cuestionario-activo")
    @Operation(summary = "Devuelve candidatos que ya tienen un cuestionario activo",
    description = "Si devuelve una lista vacia se puede continuar")
    @ApiResponse(responseCode = "200", description = "Candidatos con cuestionario activo o en proceso (vacia si se puede continuar)")
    @ApiResponse(responseCode = "400", description = "Lista de legajos vacía o con valores inválidos", content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public List<CandidatoDTO> conCuestionario(
            @Valid @RequestBody SeleccionCandidatosRequest datos
    ){
        return gestorDeEvaluaciones.verificarCuestionariosActivos(datos.candidatosDTO());
    }

    @GetMapping("/puestos")
    @Operation(summary = "Lista de puestos para desplegable")
    public List<PuestoDTO> obtenerPuestos(){
        return gestorDeEvaluaciones.obtenerPuestos();
    }

    @GetMapping("/puestos/{codigo}")
    @Operation(summary = "Seleccionar puesto para mostrar competencias y minimos")
    @ApiResponse(responseCode = "200", description = "Puesto encontrado")
    @ApiResponse(responseCode = "404", description = "No existe o está dado de baja", content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public PuestoDTO seleccionar(
            @PathVariable("codigo") int codigo
    ){
        return gestorDeEvaluaciones.seleccionarPuesto(codigo);
    }

    @GetMapping("/puestos/{codigo}/competencias-no-evaluables")
    @Operation(summary = "Listar competencias no evaluables",
            description = "Si la lista esta vacia se puede continuar")
    @ApiResponse(responseCode = "200", description = "Competencias no evaluables (vacía si todas se pueden evaluar)")
    @ApiResponse(responseCode = "404", description = "No existe el puesto o está dado de baja", content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public List<CompetenciaDTO> noEvaluables(
            @PathVariable("codigo") int codigo
    ){
        return gestorDeEvaluaciones.verificarCompetenciasEvaluables(codigo);
    }

    @PostMapping("/claves")
    @Operation(summary = "Generar claves sin guardar")
    @ApiResponse(responseCode = "200", description = "Claves generadas")
    @ApiResponse(responseCode = "400", description = "Lista vacía, legajos inválidos o candidato repetido", content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "Algún candidato no existe o está dado de baja", content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public List<ClavesCandidatoDTO> generarClaves(
            @Valid @RequestBody SeleccionCandidatosRequest datos
    ){
        return gestorDeEvaluaciones.generarClaves(datos.candidatosDTO());
    }

    @PostMapping
    @Operation(summary = "Guardar evaluación y cuestionarios")
    @ApiResponse(responseCode = "201", description = "Evaluación y cuestionarios guardados")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, candidato repetido o con cuestionario activo, competencias no evaluables o clave inválida/repetida/en uso",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe o está dado de baja el puesto o algún candidato",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<Void> finalizar(
            @Valid @RequestBody AltaEvaluacionRequest datos,
            @Parameter(hidden = true)
            @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario
    ){
        gestorDeEvaluaciones.generarEvaluacion(datos.clavesDTO(), datos.codigoPuesto(), idUsuario);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/claves/excel")
    @Operation(summary = "Exportar claves a Excel (.xls)",
            description = "Devuelve el archivo con Content-Disposition: attachment.")
    @ApiResponse(responseCode = "200", description = "Archivo Excel con las claves de los candidatos",
            content = @Content(mediaType = "application/vnd.ms-excel"))
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "404", description = "No existe el puesto o está dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResponseEntity<byte[]> exportarClavesExcel(@Valid @RequestBody AltaEvaluacionRequest datos) {
        return Descargas.descargar(
                gestorDeEvaluaciones.exportarListaCandidatosConClaves(datos.clavesDTO(), datos.codigoPuesto()));
    }
}
