package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.CandidatoDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * Candidatos elegidos en el primer paso del CU25. Se usa para ver cuáles ya tienen un cuestionario activo
 * y para generar las claves.
 */
public record SeleccionCandidatosRequest(
        @Schema(example = "[1001, 1003]")
        @NotEmpty(message = "Seleccione al menos un candidato")
        List<@NotNull @Positive Integer> legajos) {

    /** Los candidatos como los recibe {@code GestorDeEvaluaciones}: solo usa el legajo. */
    public List<CandidatoDTO> candidatosDTO() {
        return legajos.stream().map(legajo -> new CandidatoDTO(legajo, null, null)).toList();
    }
}
