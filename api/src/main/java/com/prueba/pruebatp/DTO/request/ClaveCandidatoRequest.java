package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * Un candidato con la clave que se le generó. Va dentro del AltaEvaluacionRequest y tiene
 * los mismos campos que ClavesCandidatoDTO
 * */
public record ClaveCandidatoRequest(
        @Schema(example = "1001")
        @NotNull(message = "Falta el número de candidato")
        @Positive(message = "El número de candidato debe ser positivo")
        Integer nroCandidato,

        @Schema(example = "AB12CD34")
        @NotBlank(message = "Falta la clave de acceso")
        @Pattern(regexp = "[A-Za-z0-9]{8}", message = "La clave de acceso debe tener 8 letras o números")
        String claveAcceso,

        @Schema(example = "PEREZ") String apellido,
        @Schema(example = "JUAN") String nombre,
        @Schema(example = "DNI") String tipoDocumento,
        @Schema(example = "20111222") String nroDocumento) {

    /** Lo convierte al DTO que reciben {@code generarEvaluacion} y la exportación a Excel. */
    public ClavesCandidatoDTO aDTO() {
        return new ClavesCandidatoDTO(apellido, nombre, tipoDocumento, nroDocumento, nroCandidato, claveAcceso);
    }
}
