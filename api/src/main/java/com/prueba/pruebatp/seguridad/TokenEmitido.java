package com.prueba.pruebatp.seguridad;

import java.time.Instant;

/**
 * Token recién firmado y el momento en que vence.
 *
 * @param token    el JWT {@code Authorization: Bearer <token>}
 * @param expiraEn fecha y hora de vencimiento
 */
public record TokenEmitido(String token, Instant expiraEn) {
}
