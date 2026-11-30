package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Alta de opción de respuesta. El orden de los ítems es el de la lista.
 */
public record OpcionDeRespuestaRequest(
        @Schema(example = "FRECUENCIA 3")
        @NotBlank(message = "Ingrese el nombre de la opción de respuesta")
        @Size(max = 255, message = "El nombre tiene como máximo 255 caracteres")
        String nombre,

        @Schema(example = "NUNCA, A VECES, SIEMPRE")
        @Size(max = 255, message = "La descripción tiene como máximo 255 caracteres")
        String descripcion,

        @NotNull(message = "Ingrese los ítems")
        @Size(min = 2, message = "La opción de respuesta debe tener al menos 2 ítems")
        List<@Valid @NotNull ItemOpcionRequest> items) {

    /** Los ítems, convertidos al DTO que recibe {@code GestorOpcionesDeRespuestas}. */
    public List<ItemOpcionDTO> itemsDTO() {
        return items.stream().map(ItemOpcionRequest::aDTO).toList();
    }
}