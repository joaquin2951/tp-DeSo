package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.LineaOrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.OrdenDeMeritoDTO;

import java.awt.Desktop;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Reporte imprimible del orden de mérito. Genera una página HTML en la carpeta CapitalHumano-Reportes del
 * usuario y la abre en el navegador, que muestra directamente el diálogo de impresión (se puede imprimir en
 * papel o guardar como PDF).
 */
public class ReporteOrdenDeMerito implements Reportable {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final OrdenDeMeritoDTO orden;
    private Path archivoGenerado;

    public ReporteOrdenDeMerito(OrdenDeMeritoDTO orden) {
        this.orden = orden;
    }

    @Override
    public void emitirReporte() {
        try {
            Path carpeta = Path.of(System.getProperty("user.home"), "CapitalHumano-Reportes");
            Files.createDirectories(carpeta);
            String nombre = "OrdenDeMerito_" + orden.getNombrePuesto().replaceAll("[^A-Za-z0-9]+", "") + "_"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".html";
            archivoGenerado = carpeta.resolve(nombre);
            Files.writeString(archivoGenerado, construirHtml(), StandardCharsets.UTF_8);

            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(archivoGenerado.toUri());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el reporte", e);
        }
    }

    public Path getArchivoGenerado() {
        return archivoGenerado;
    }


    private String construirHtml() {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\">")
                .append("<title>Orden de Mérito - ").append(esc(orden.getNombrePuesto())).append("</title>")
                .append("<style>")
                .append("body{font-family:Arial,sans-serif;margin:32px;color:#111}")
                .append("h1{font-size:22px;margin:0 0 4px}h2{font-size:15px;margin:22px 0 6px}")
                .append(".meta{color:#444;font-size:13px;margin-bottom:4px}")
                .append("table{border-collapse:collapse;width:100%;font-size:12px}")
                .append("th,td{border:1px solid #999;padding:5px 7px;text-align:left}")
                .append("th{background:#e8e8e8}.ok{color:#116611}.no{color:#a11}")
                .append("@media print{body{margin:12px}}")
                .append("</style></head><body>");

        sb.append("<h1>Reporte - Orden de Mérito</h1>");
        sb.append("<div class=\"meta\"><b>Puesto:</b> ").append(orden.getCodigoPuesto()).append(" - ")
                .append(esc(orden.getNombrePuesto())).append("</div>");
        sb.append("<div class=\"meta\"><b>Empresa:</b> ").append(esc(orden.getNombreEmpresa())).append("</div>");
        sb.append("<div class=\"meta\"><b>Evaluaciones:</b> ").append(esc(String.join("; ", orden.getEvaluaciones())))
                .append("</div>");
        sb.append("<div class=\"meta\"><b>Fecha de emisión:</b> ").append(fecha(orden.getFechaGeneracion()))
                .append(" &nbsp; <b>Postulantes:</b> ").append(orden.getCantidadPostulantes()).append("</div>");

        sb.append("<h2 class=\"ok\">Candidatos Aprobados (cumplen ponderaciones mínimas)</h2>");
        tablaRanking(sb, lineas(l -> "APROBADO".equals(l.getEstadoFinal())));
        sb.append("<h2 class=\"no\">Candidatos NO Aprobados (no cumplen ponderaciones mínimas)</h2>");
        tablaRanking(sb, lineas(l -> "NO_APROBADO".equals(l.getEstadoFinal())));
        sb.append("<h2>Resto de candidatos (cuestionario incompleto)</h2>");
        tablaResto(sb, lineas(l -> !"APROBADO".equals(l.getEstadoFinal()) && !"NO_APROBADO".equals(l.getEstadoFinal())));
        sb.append("<p class=\"meta\">Estado: A = Activo, E = En proceso, I = Incompleto, S = Sin contestar</p>");

        sb.append("<script>window.onload=function(){window.print();};</script></body></html>");
        return sb.toString();
    }

    private List<LineaOrdenDeMeritoDTO> lineas(Predicate<LineaOrdenDeMeritoDTO> filtro) {
        return orden.getLineasRanking().stream().filter(filtro).toList();
    }

    private void tablaRanking(StringBuilder sb, List<LineaOrdenDeMeritoDTO> lineas) {
        sb.append("<table><tr><th>#</th><th>Tipo Doc</th><th>Nro Doc</th><th>Apellido</th><th>Nombre</th>")
                .append("<th>Puntaje</th><th>Fecha Inicio</th><th>Fecha Fin</th><th>Accesos</th></tr>");
        for (LineaOrdenDeMeritoDTO l : lineas) {
            sb.append("<tr><td>").append(l.getPosicionRanking()).append("</td><td>").append(esc(l.getTipoDocumento()))
                    .append("</td><td>").append(esc(l.getNroDocumento())).append("</td><td>").append(esc(l.getApellidoCandidato()))
                    .append("</td><td>").append(esc(l.getNombreCandidato())).append("</td><td>")
                    .append(String.format(Locale.forLanguageTag("es-AR"), "%.2f", l.getPuntajeFinal()))
                    .append("</td><td>").append(fecha(l.getFechaInicio())).append("</td><td>").append(fecha(l.getFechaFin()))
                    .append("</td><td>").append(l.getAccesos()).append("</td></tr>");
        }
        if (lineas.isEmpty()) {
            sb.append("<tr><td colspan=\"9\">Sin candidatos</td></tr>");
        }
        sb.append("</table>");
    }

    private void tablaResto(StringBuilder sb, List<LineaOrdenDeMeritoDTO> lineas) {
        sb.append("<table><tr><th>Estado</th><th>Tipo Doc</th><th>Nro Doc</th><th>Apellido</th><th>Nombre</th>")
                .append("<th>Fecha Inicio</th><th>Último Ingreso</th><th>Accesos</th></tr>");
        for (LineaOrdenDeMeritoDTO l : lineas) {
            sb.append("<tr><td>").append(l.getEstadoFinal().charAt(0)).append("</td><td>").append(esc(l.getTipoDocumento()))
                    .append("</td><td>").append(esc(l.getNroDocumento())).append("</td><td>").append(esc(l.getApellidoCandidato()))
                    .append("</td><td>").append(esc(l.getNombreCandidato())).append("</td><td>").append(fecha(l.getFechaInicio()))
                    .append("</td><td>").append(fecha(l.getFechaUltimoIngreso())).append("</td><td>").append(l.getAccesos())
                    .append("</td></tr>");
        }
        if (lineas.isEmpty()) {
            sb.append("<tr><td colspan=\"8\">Sin candidatos</td></tr>");
        }
        sb.append("</table>");
    }

    private String fecha(LocalDate fecha) {
        return fecha == null ? "-" : fecha.format(FECHA);
    }

    private String esc(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
