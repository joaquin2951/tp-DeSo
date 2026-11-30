package com.prueba.pruebatp.DTO.request;


import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Un ítem de una opción de respuesta. Va dentro de {@link OpcionDeRespuestaRequest}.
 */
public record ItemOpcionRequest(
        @Schema(description = "Vacío en el alta. En la modificación, el id del ítem existente.",
                nullable = true)
        Integer idItemOpcion,

        @Schema(example = "A MENUDO")
        @NotBlank(message = "Cada ítem debe tener una descripción")
        @Size(max = 255, message = "La descripción del ítem tiene como máximo 255 caracteres")
        String descripcion) {

    /** Lo convierte al DTO que recibe {@code GestorOpcionesDeRespuestas}. */
    public ItemOpcionDTO aDTO() {
        return new ItemOpcionDTO(idItemOpcion == null ? 0 : idItemOpcion, 0, descripcion);
    }
}
