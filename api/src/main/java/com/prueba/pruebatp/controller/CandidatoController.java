package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.ResultadoImportacionDTO;
import com.prueba.pruebatp.exception.ArchivoInvalidoException;
import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import com.prueba.pruebatp.services.GestorDeCandidatos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Importar candidatos */
@RestController
@RequestMapping("/api/candidatos")
@Tag(name = "Candidatos", description = "Importación de candidatos desde un archivo CSV")
public class CandidatoController {

    static final String MSG_SIN_ARCHIVO = "Debe seleccionar el archivo CSV a importar.";

    private final GestorDeCandidatos gestorDeCandidatos;

    public CandidatoController(GestorDeCandidatos gestorDeCandidatos) {
        this.gestorDeCandidatos = gestorDeCandidatos;
    }

    /**
     * Importa candidatos desde un archivo CSV. El archivo debe tener un encabezado con los nombres de las columnas.
     * Las filas con errores no frenan la importación: se informan en el resultado
     * @param archivo   archivo .csv con los datos de los candidatos a importar
     * @param idUsuario id del consultor logueado, que deja el interceptor (no lo manda el cliente)
     * @return 200 con el resultado de la importación (ResultadoImportacionDTO)
     * @throws ArchivoInvalidoException si no hay archivo, no es .csv, no se puede leer o no tiene el formato esperado
     */
    @PostMapping(value = "/importacion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Importar candidatos desde un archivo CSV",
            description = "Separado por punto y coma, con las 11 columnas de ejemplos/candidatos_ejemplo.csv.")
    @ApiResponse(responseCode = "200", description = "Importación realizada (las filas con error vienen en 'errores')",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ResultadoImportacionDTO.class)))
    @ApiResponse(responseCode = "400", description = "Sin archivo, no es .csv, no se pudo leer o el encabezado es inválido",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "413", description = "El archivo supera los 5 MB",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public ResultadoImportacionDTO importarCandidatos(
            @RequestParam("archivo") MultipartFile archivo,
            @Parameter(hidden = true)
            @RequestAttribute(InterceptorDeAutenticacion.ID_USUARIO) int idUsuario
    ) {
        if (archivo.isEmpty()) {
            throw new ArchivoInvalidoException(MSG_SIN_ARCHIVO);
        }
        String nombre = archivo.getOriginalFilename();
        if (nombre == null || !nombre.toLowerCase().endsWith(".csv")) {
            throw new ArchivoInvalidoException("El archivo debe tener extensión .csv.");
        }
        try {
            return gestorDeCandidatos.importarCandidatos(archivo.getBytes(), idUsuario);
        } catch (IOException e) {
            throw new ArchivoInvalidoException("No se pudo leer el archivo " + nombre + ".");
        }
    }
}
