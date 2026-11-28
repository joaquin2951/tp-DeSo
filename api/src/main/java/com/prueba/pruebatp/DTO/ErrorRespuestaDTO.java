package com.prueba.pruebatp.DTO;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Cuerpo de todas las respuestas de error de la API, para que el frontend las muestre de forma uniforme.
 *
 * @param estado    código HTTP (400, 404, 409, ...)
 * @param error     descripción corta del código HTTP
 * @param mensaje   mensaje para mostrar al usuario
 * @param ruta      ruta del pedido que falló
 * @param fechaHora momento del error
 * @param campos    errores por campo cuando falla la validación de los datos de entrada (vacío en otro caso)
 */
public record ErrorRespuestaDTO(int estado, String error, String mensaje, String ruta,
                                LocalDateTime fechaHora, Map<String, String> campos) {

    public ErrorRespuestaDTO(int estado, String error, String mensaje, String ruta) {
        this(estado, error, mensaje, ruta, LocalDateTime.now(), Map.of());
    }
}
