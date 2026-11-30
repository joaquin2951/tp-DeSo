package com.prueba.pruebatp.DTO;

import com.prueba.pruebatp.enums.TipoDeLogueo;

import java.time.Instant;

/**
 * Respuesta de los dos logins. El frontend guarda todo el objeto en la sesión y manda el {@code token}
 * en cada pedido, en el encabezado {@code Authorization: Bearer <token>}.
 *
 * @param token    JWT firmado
 * @param rol      CONSULTOR o CANDIDATO
 * @param id       idUsuario del consultor, o legajo del candidato
 * @param nombre   nombre del usuario
 * @param apellido apellido del usuario
 * @param expiraEn vencimiento del token
 */
public record LoginResponse(String token, TipoDeLogueo rol, int id, String nombre, String apellido,
                            Instant expiraEn) {
}
