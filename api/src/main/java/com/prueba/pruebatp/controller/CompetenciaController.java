package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.services.GestorDeCompetencias;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/competencias")
@Tag(name = "Competencias", description = "Búsqueda y alta de competencias (CU012, CU013)")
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

    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener una competencia por su código")
    @ApiResponse(responseCode = "200", description = "Competencia encontrada")
    @ApiResponse(responseCode = "404", description = "No existe una competencia con ese código",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public CompetenciaDTO obtener(@PathVariable("codigo") int codigo) {
        return gestorDeCompetencias.obtenerCompetenciaDTO(codigo);
    }
}
