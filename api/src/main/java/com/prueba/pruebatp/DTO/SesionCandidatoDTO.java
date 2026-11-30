package com.prueba.pruebatp.DTO;

/**
 * Candidato autenticado y el cuestionario con el que ingreso. Lo devuelve
 * {@code GestorDeAutenticacion.autenticarCandidato} para armar el token.
 */
public record SesionCandidatoDTO(int legajo, String nombre, String apellido, int idCuestionario) {
}
