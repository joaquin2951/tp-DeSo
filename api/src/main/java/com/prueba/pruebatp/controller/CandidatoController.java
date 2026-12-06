package com.prueba.pruebatp.controller;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.ResultadoImportacionDTO;
import com.prueba.pruebatp.exception.ArchivoInvalidoException;
import com.prueba.pruebatp.services.GestorDeCandidatos;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;

/** importacion de candidatos */
@RestController
@RequestMapping("/api/candidatos")
public class CandidatoController {
    
    private final GestorDeCandidatos gestorDeCandidatos;

    public CandidatoController(GestorDeCandidatos gestorDeCandidatos) {
        this.gestorDeCandidatos = gestorDeCandidatos;
    }

    /**
     * Importa candidatos desde un archivo. El archivo debe tener un encabezado con los nombres de las columnas.
     * @param archivo archivo con los datos de los candidatos a importar
     * @param idUsuario id del consultor logueado, que deja el interceptor.
     * @return 200 con el resultado de la importación (ResultadoImportacionDTO).
     * @throws ArchivoInvalidoException si el archivo no se puede leer o no tiene el formato esperado
     */
    @PostMapping(value="/importacion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Importar candidatos desde un archivo")
    @ApiResponse(responseCode = "200", description = "Importación exitosa", 
                 content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ResultadoImportacionDTO.class)))
    @ApiResponse(responseCode = "400", description = "Archivo inválido o no se pudo leer",
                 content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorRespuestaDTO.class))
    )
    public ResponseEntity<ResultadoImportacionDTO> importarCandidatos( @RequestParam("archivo") MultipartFile archivo, 
                                    @RequestParam("idUsuario") int idUsuario)
    {
        if(archivo.isEmpty()){
            throw new ArchivoInvalidoException("El archivo de importacion de candidatos no puede ser vacio");
        }
        try{
            ResultadoImportacionDTO resultado = gestorDeCandidatos.importarCandidatos(archivo.getBytes(), idUsuario);
            return ResponseEntity.status(200).body(resultado);
        }
        catch(IOException e){
            throw new ArchivoInvalidoException("No se pudo leer el archivo de importacion de candidatos");
            // No estoy seguro de si esto debería ser una ValidacionNegocioException o una ArchivoInvalidoException.
        }
    }

}
