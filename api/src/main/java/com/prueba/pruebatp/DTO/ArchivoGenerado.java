package com.prueba.pruebatp.DTO;

/**
 * Un archivo generado para descargar.
 * @param nombre         nombre para el archivo, con extensión
 * @param tipoDeContenido tipo MIME, por ejemplo {@code text/html}
 * @param contenido      bytes del archivo
 */
public record ArchivoGenerado(String nombre, String tipoDeContenido, byte[] contenido) {
}
