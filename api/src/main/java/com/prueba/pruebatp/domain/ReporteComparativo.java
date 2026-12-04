package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.FilaComparativaDTO;
import com.prueba.pruebatp.DTO.ReporteComparativoDTO;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reporte comparativo de un candidato
*/
public class ReporteComparativo extends ReporteHtml {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String COLOR_REQUERIDO = "#3b82d6";
    private static final String COLOR_OBTENIDO = "#c9f5d6";

    private final ReporteComparativoDTO reporte;

    public ReporteComparativo(ReporteComparativoDTO reporte) {
        this.reporte = reporte;
    }

    @Override
    protected String titulo() {
        return "Reporte de Candidato";
    }

    @Override
    protected String identificacion() {
        return reporte.getNombreCandidato();
    }

    @Override
    protected String nombreBase() {
        return "ReporteComparativo_" + paraNombreDeArchivo(reporte.getNombreCandidato());
    }

    @Override
    protected String estilosPropios() {
        return "h1{font-size:22px;margin:0 0 12px}"
                + ".datos{border:1px solid #999;border-radius:6px;padding:10px 14px;font-size:13px;display:grid;"
                + "grid-template-columns:1fr 1fr;gap:6px 30px}"
                + "table{font-size:13px}"
                + "th,td{border:1px solid #999;padding:6px 8px;text-align:center}"
                + "td.izq{text-align:left}tr.total td{font-weight:bold;background:#f2f2f2}"
                + ".ok{color:#116611;font-weight:bold;font-size:16px}.no{color:#c11;font-weight:bold;font-size:16px}"
                + ".resultado{margin-top:16px;padding:10px 18px;border:2px solid;display:inline-block;font-size:20px;"
                + "font-weight:bold}"
                + ".resultado span{font-size:30px;margin-left:18px}"
                + ".resultado.ap{border-color:#3a3;color:#333}.resultado.ap span{color:#3a3}"
                + ".resultado.nap{border-color:#c11;color:#333}.resultado.nap span{color:#c11}"
                + ".leyenda{font-size:12px;margin-top:4px}"
                + ".leyenda span{display:inline-block;width:12px;height:12px;margin:0 4px 0 14px;vertical-align:middle}";
    }

    @Override
    protected void escribirEncabezado(StringBuilder html) {
        html.append("<div class=\"datos\">")
                .append("<div><b>Emitido:</b> ").append(fecha(reporte.getEmitidoFecha())).append(" a las ")
                .append(reporte.getEmitidoHora().format(HORA)).append("</div>")
                .append("<div><b>Por el usuario:</b> ").append(esc(reporte.getNombreUsuarioEmision())).append(" - ")
                .append(esc(reporte.getDniUsuarioEmision())).append("</div>")
                .append("<div><b>Función:</b> ").append(esc(reporte.getNombreFuncion())).append("</div>")
                .append("<div><b>Candidato:</b> ").append(esc(reporte.getNombreCandidato())).append("</div>")
                .append("<div><b>Empresa:</b> ").append(esc(reporte.getNombreEmpresa())).append("</div>")
                .append("<div><b>DNI:</b> ").append(esc(reporte.getDniCandidato())).append("</div>")
                .append("</div>");
    }

    @Override
    protected void escribirCuerpo(StringBuilder html) {
        escribirTabla(html);
        html.append("<div class=\"resultado ").append(reporte.isAprobado() ? "ap" : "nap").append("\">Resultado:<span>")
                .append(reporte.isAprobado() ? "APROBADO" : "NO APROBADO").append("</span></div>");

        html.append("<h2>Gráfico comparativo</h2>");
        html.append(graficoSvg(reporte.getFilasCompetencias()));
        html.append("<div class=\"leyenda\"><span style=\"background:").append(COLOR_REQUERIDO)
                .append("\"></span>Requerido<span style=\"background:").append(COLOR_OBTENIDO)
                .append(";border:1px solid #9c9\"></span>Obtenido</div>");
    }

    private void escribirTabla(StringBuilder html) {
        html.append("<h2>Tabla de valores</h2>");
        html.append("<table><tr><th>Competencia</th><th>Valor Requerido</th><th>Valor Obtenido</th>")
                .append("<th>Diferencia</th><th>Estado</th></tr>");
        List<FilaComparativaDTO> filas = new ArrayList<>(reporte.getFilasCompetencias());
        filas.add(reporte.getFilaTotal());
        for (FilaComparativaDTO f : filas) {
            html.append(f.isTotal() ? "<tr class=\"total\">" : "<tr>")
                    .append("<td class=\"izq\">").append(esc(f.getNombreCompetencia())).append("</td><td>")
                    .append(num(f.getPuntajeRequerido())).append("</td><td>").append(num(f.getPuntajeObtenido()))
                    .append("</td><td>").append(conSigno(f.getDiferencia()))
                    .append("</td><td class=\"").append(f.isCumple() ? "ok\">&#10004;" : "no\">&#10006;")
                    .append("</td></tr>");
        }
        html.append("</table>");
    }

    // Gráfico de barras horizontales por competencia
    private String graficoSvg(List<FilaComparativaDTO> filas) {
        final int ancho = 720, izq = 170, der = 30, arriba = 10, abajo = 30, barra = 18, separacion = 16;
        double max = 10;
        for (FilaComparativaDTO f : filas) {
            max = Math.max(max, Math.max(f.getPuntajeRequerido(), f.getPuntajeObtenido()));
        }
        max = Math.ceil(max);

        int alto = arriba + abajo + filas.size() * (2 * barra + separacion);
        double areaAncho = ancho - izq - der;
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\" "
                        + "font-family=\"Arial\" font-size=\"11\">", ancho, alto, ancho, alto));

        // líneas verticales y escala del eje X
        for (int v = 0; v <= max; v++) {
            double x = izq + areaAncho * v / max;
            sb.append(String.format(Locale.ROOT,
                    "<line x1=\"%.1f\" y1=\"%d\" x2=\"%.1f\" y2=\"%d\" stroke=\"#ddd\"/>", x, arriba, x, alto - abajo));
            sb.append(String.format(Locale.ROOT,
                    "<text x=\"%.1f\" y=\"%d\" text-anchor=\"middle\" fill=\"#444\">%d</text>", x, alto - abajo + 16, v));
        }

        for (int i = 0; i < filas.size(); i++) {
            FilaComparativaDTO f = filas.get(i);
            int y = arriba + separacion / 2 + i * (2 * barra + separacion);
            barra(sb, izq, y, barra, f.getPuntajeRequerido(), max, areaAncho, COLOR_REQUERIDO, "#fff");
            barra(sb, izq, y + barra, barra, f.getPuntajeObtenido(), max, areaAncho, COLOR_OBTENIDO, "#111");

            String etiqueta = f.getNombreCompetencia().length() > 26
                    ? f.getNombreCompetencia().substring(0, 25) + "…" : f.getNombreCompetencia();
            sb.append(String.format(Locale.ROOT,
                    "<text x=\"%d\" y=\"%d\" text-anchor=\"end\" fill=\"#111\">%s</text>",
                    izq - 8, y + barra + 4, esc(etiqueta)));
        }
        sb.append(String.format(Locale.ROOT, "<line x1=\"%d\" y1=\"%d\" x2=\"%d\" y2=\"%d\" stroke=\"#555\"/>",
                izq, arriba, izq, alto - abajo));
        sb.append("</svg>");
        return sb.toString();
    }

    private void barra(StringBuilder sb, int x, int y, int alto, double valor, double max, double areaAncho,
                       String color, String colorTexto) {
        double ancho = areaAncho * valor / max;
        sb.append(String.format(Locale.ROOT,
                "<rect x=\"%d\" y=\"%d\" width=\"%.1f\" height=\"%d\" fill=\"%s\"/>", x, y, ancho, alto, color));
        boolean adentro = ancho > 30;
        sb.append(String.format(Locale.ROOT,
                "<text x=\"%.1f\" y=\"%d\" text-anchor=\"%s\" fill=\"%s\">%s</text>",
                adentro ? x + ancho - 4 : x + ancho + 4, y + alto - 5, adentro ? "end" : "start",
                adentro ? colorTexto : "#111", num(valor)));
    }
}
