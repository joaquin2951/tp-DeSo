package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.ArchivoGenerado;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Acá usamos el patrón Template Method: tenemos un esqueleto comun de los reportes imprimibles en HTML
 */
public abstract class ReporteHtml implements Reportable {

    private static final String TIPO_HTML = "text/html; charset=UTF-8";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter MARCA_DE_TIEMPO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");

    private static final String ESTILOS_COMUNES =
            "body{font-family:Arial,sans-serif;margin:32px;color:#111}"
                    + "h2{font-size:15px;margin:22px 0 6px}"
                    + "table{border-collapse:collapse;width:100%}"
                    + "th{background:#e8e8e8}"
                    + "@media print{body{margin:12px}}";

    
    @Override
    public final ArchivoGenerado emitirReporte() {
        StringBuilder html = new StringBuilder();
        abrirDocumento(html);
        escribirTitulo(html);
        escribirEncabezado(html);
        escribirCuerpo(html);
        cerrarDocumento(html);
        String nombre = nombreBase() + "_" + LocalDateTime.now().format(MARCA_DE_TIEMPO) + ".html";
        return new ArchivoGenerado(nombre, TIPO_HTML, html.toString().getBytes(StandardCharsets.UTF_8));
    }

    

    /** Título del reporte */
    protected abstract String titulo();

    /** De qué o de quién es el reporte  */
    protected abstract String identificacion();

    /** Datos de cabecera */
    protected abstract void escribirEncabezado(StringBuilder html);

    /** Contenido principal */
    protected abstract void escribirCuerpo(StringBuilder html);

    /** Comienzo del nombre del archivo */
    protected abstract String nombreBase();

    
    protected String estilosPropios() {
        return "";
    }

   

    private void abrirDocumento(StringBuilder html) {
        html.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\">")
                .append("<title>").append(esc(titulo())).append(" - ").append(esc(identificacion())).append("</title>")
                .append("<style>").append(ESTILOS_COMUNES).append(estilosPropios()).append("</style>")
                .append("</head><body>");
    }

    private void escribirTitulo(StringBuilder html) {
        html.append("<h1>").append(esc(titulo())).append("</h1>");
    }

    private void cerrarDocumento(StringBuilder html) {
        html.append("<script>window.onload=function(){window.print();};</script></body></html>");
    }

   

    
    protected static String esc(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    
    protected static String num(double valor) {
        return String.format(ES_AR, "%.2f", valor);
    }

       protected static String conSigno(double valor) {
        return String.format(ES_AR, "%+.2f", valor);
    }

       protected static String fecha(LocalDate fecha) {
        return fecha == null ? "-" : fecha.format(FECHA);
    }

   
    protected static String paraNombreDeArchivo(String texto) {
        if (texto == null) return "";
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.replaceAll("[^A-Za-z0-9]+", "");
    }
}
