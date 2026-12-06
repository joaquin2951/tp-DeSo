package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.CandidatoDTO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.DTO.request.SeleccionCandidatosRequest;
import com.prueba.pruebatp.services.GestorDeEvaluaciones;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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


}
