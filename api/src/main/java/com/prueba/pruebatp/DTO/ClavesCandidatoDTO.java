package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Candidato con la clave de acceso que se le asignó para el cuestionario */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClavesCandidatoDTO {
    private String apellido;
    private String nombre;
    private String tipoDocumento;
    private String nroDocumento;
    private int nroCandidato;
    private String claveAcceso;
}
