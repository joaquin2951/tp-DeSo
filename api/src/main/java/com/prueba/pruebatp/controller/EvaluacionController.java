package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.CandidatoDTO;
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
    description = "Si devuelve una lista vacia sse pede continuar")
    @ApiResponse(responseCode = "200", description = "Candidatos con custionario activo o en proceso (vacia si se puede continuar)")
    @ApiResponse(responseCode = "400", description = "Lista de legajos vacía o con valores inválidos", content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public List<CandidatoDTO> conCuestionario(
            @Valid @RequestBody SeleccionCandidatosRequest datos
    ){
        return gestorDeEvaluaciones.verificarCuestionariosActivos(datos.candidatosDTO());
    }

}
