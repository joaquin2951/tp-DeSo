package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.LineaOrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.OrdenDeMeritoDTO;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Reporte del orden de mérito de un puesto
 */
public class ReporteOrdenDeMerito extends ReporteHtml {

    private final OrdenDeMeritoDTO orden;

    public ReporteOrdenDeMerito(OrdenDeMeritoDTO orden) {
        this.orden = orden;
    }

    @Override
    protected String titulo() {
        return "Reporte - Orden de Mérito";
    }

    @Override
    protected String identificacion() {
        return orden.getNombrePuesto();
    }

    @Override
    protected String nombreBase() {
        return "OrdenDeMerito_" + paraNombreDeArchivo(orden.getNombrePuesto());
    }

    @Override
    protected String estilosPropios() {
        return "h1{font-size:22px;margin:0 0 4px}"
                + ".meta{color:#444;font-size:13px;margin-bottom:4px}"
                + "table{font-size:12px}"
                + "th,td{border:1px solid #999;padding:5px 7px;text-align:left}"
                + ".ok{color:#116611}.no{color:#a11}";
    }

    @Override
    protected void escribirEncabezado(StringBuilder html) {
        html.append("<div class=\"meta\"><b>Puesto:</b> ").append(orden.getCodigoPuesto()).append(" - ")
                .append(esc(orden.getNombrePuesto())).append("</div>");
        html.append("<div class=\"meta\"><b>Empresa:</b> ").append(esc(orden.getNombreEmpresa())).append("</div>");
        html.append("<div class=\"meta\"><b>Evaluaciones:</b> ")
                .append(esc(String.join("; ", orden.getEvaluaciones()))).append("</div>");
        html.append("<div class=\"meta\"><b>Fecha de emisión:</b> ").append(fecha(orden.getFechaGeneracion()))
                .append(" &nbsp; <b>Postulantes:</b> ").append(orden.getCantidadPostulantes()).append("</div>");
    }

    @Override
    protected void escribirCuerpo(StringBuilder html) {
        html.append("<h2 class=\"ok\">Candidatos Aprobados (cumplen ponderaciones mínimas)</h2>");
        tablaRanking(html, lineas(l -> "APROBADO".equals(l.getEstadoFinal())));
        html.append("<h2 class=\"no\">Candidatos NO Aprobados (no cumplen ponderaciones mínimas)</h2>");
        tablaRanking(html, lineas(l -> "NO_APROBADO".equals(l.getEstadoFinal())));
        html.append("<h2>Resto de candidatos (cuestionario incompleto)</h2>");
        tablaResto(html, lineas(l -> !"APROBADO".equals(l.getEstadoFinal())
                && !"NO_APROBADO".equals(l.getEstadoFinal())));
        html.append("<p class=\"meta\">Estado: A = Activo, E = En proceso, I = Incompleto, S = Sin contestar</p>");
    }

    private List<LineaOrdenDeMeritoDTO> lineas(Predicate<LineaOrdenDeMeritoDTO> filtro) {
        return orden.getLineasRanking().stream().filter(filtro).toList();
    }

    private void tablaRanking(StringBuilder html, List<LineaOrdenDeMeritoDTO> lineas) {
        html.append("<table><tr><th>#</th><th>Tipo Doc</th><th>Nro Doc</th><th>Apellido</th><th>Nombre</th>")
                .append("<th>Puntaje</th><th>Fecha Inicio</th><th>Fecha Fin</th><th>Accesos</th></tr>");
        for (LineaOrdenDeMeritoDTO l : lineas) {
            html.append("<tr><td>").append(l.getPosicionRanking()).append("</td><td>").append(esc(l.getTipoDocumento()))
                    .append("</td><td>").append(esc(l.getNroDocumento())).append("</td><td>")
                    .append(esc(l.getApellidoCandidato())).append("</td><td>").append(esc(l.getNombreCandidato()))
                    .append("</td><td>").append(String.format(Locale.forLanguageTag("es-AR"), "%.2f", l.getPuntajeFinal()))
                    .append("</td><td>").append(fecha(l.getFechaInicio())).append("</td><td>").append(fecha(l.getFechaFin()))
                    .append("</td><td>").append(l.getAccesos()).append("</td></tr>");
        }
        if (lineas.isEmpty()) {
            html.append("<tr><td colspan=\"9\">Sin candidatos</td></tr>");
        }
        html.append("</table>");
    }

    private void tablaResto(StringBuilder html, List<LineaOrdenDeMeritoDTO> lineas) {
        html.append("<table><tr><th>Estado</th><th>Tipo Doc</th><th>Nro Doc</th><th>Apellido</th><th>Nombre</th>")
                .append("<th>Fecha Inicio</th><th>Último Ingreso</th><th>Accesos</th></tr>");
        for (LineaOrdenDeMeritoDTO l : lineas) {
            html.append("<tr><td>").append(l.getEstadoFinal().charAt(0)).append("</td><td>")
                    .append(esc(l.getTipoDocumento())).append("</td><td>").append(esc(l.getNroDocumento()))
                    .append("</td><td>").append(esc(l.getApellidoCandidato())).append("</td><td>")
                    .append(esc(l.getNombreCandidato())).append("</td><td>").append(fecha(l.getFechaInicio()))
                    .append("</td><td>").append(fecha(l.getFechaUltimoIngreso())).append("</td><td>")
                    .append(l.getAccesos()).append("</td></tr>");
        }
        if (lineas.isEmpty()) {
            html.append("<tr><td colspan=\"8\">Sin candidatos</td></tr>");
        }
        html.append("</table>");
    }
}
