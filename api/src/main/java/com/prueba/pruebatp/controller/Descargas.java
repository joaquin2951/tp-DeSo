package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ArchivoGenerado;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/**
 * Convierte un {@link ArchivoGenerado} en una respuesta de descarga  
*/
final class Descargas {

    private Descargas() {
    }

    
    static ResponseEntity<byte[]> descargar(ArchivoGenerado archivo) {
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(archivo.nombre(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .contentType(MediaType.parseMediaType(archivo.tipoDeContenido()))
                .contentLength(archivo.contenido().length)
                .body(archivo.contenido());
    }
}
