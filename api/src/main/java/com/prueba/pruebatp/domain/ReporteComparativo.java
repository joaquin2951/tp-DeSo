package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.FilaComparativaDTO;
import com.prueba.pruebatp.DTO.ReporteComparativoDTO;

import java.awt.Desktop;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Reporte imprimible del comparativo: tabla y gráfico de barras. Genera una página HTML en la carpeta
 * CapitalHumano-Reportes del usuario y la abre en el navegador, que muestra directamente el diálogo de impresión
 * (se puede imprimir en papel o guardar como PDF).
 */
public class ReporteComparativo implements Reportable {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String COLOR_REQUERIDO = "#3b82d6";
    private static final String COLOR_OBTENIDO = "#c9f5d6";

    private final ReporteComparativoDTO reporte;
    private Path archivoGenerado;

    public ReporteComparativo(ReporteComparativoDTO reporte) {
        this.reporte = reporte;
    }

    @Override
    public void emitirReporte() {
        try {
            Path carpeta = Path.of(System.getProperty("user.home"), "CapitalHumano-Reportes");
            Files.createDirectories(carpeta);
            String nombre = "ReporteComparativo_" + reporte.getNombreCandidato().replaceAll("[^A-Za-z0-9]+", "") + "_"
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
                .append("<title>Reporte de Candidato - ").append(esc(reporte.getNombreCandidato())).append("</title>")
                .append("<style>")
                .append("body{font-family:Arial,sans-serif;margin:32px;color:#111}")
                .append("h1{font-size:22px;margin:0 0 12px}h2{font-size:15px;margin:22px 0 6px}")
                .append(".datos{border:1px solid #999;border-radius:6px;padding:10px 14px;font-size:13px;display:grid;")
                .append("grid-template-columns:1fr 1fr;gap:6px 30px}")
                .append("table{border-collapse:collapse;width:100%;font-size:13px}")
                .append("th,td{border:1px solid #999;padding:6px 8px;text-align:center}")
                .append("th{background:#e8e8e8}td.izq{text-align:left}tr.total td{font-weight:bold;background:#f2f2f2}")
                .append(".ok{color:#116611;font-weight:bold;font-size:16px}.no{color:#c11;font-weight:bold;font-size:16px}")
                .append(".resultado{margin-top:16px;padding:10px 18px;border:2px solid;display:inline-block;font-size:20px;font-weight:bold}")
                .append(".resultado span{font-size:30px;margin-left:18px}")
                .append(".resultado.ap{border-color:#3a3;color:#333}.resultado.ap span{color:#3a3}")
                .append(".resultado.nap{border-color:#c11;color:#333}.resultado.nap span{color:#c11}")
                .append(".leyenda{font-size:12px;margin-top:4px}.leyenda span{display:inline-block;width:12px;height:12px;margin:0 4px 0 14px;vertical-align:middle}")
                .append("@media print{body{margin:12px}}")
                .append("</style></head><body>");

        sb.append("<h1>Reporte de Candidato</h1>");
        sb.append("<div class=\"datos\">")
                .append("<div><b>Emitido:</b> ").append(reporte.getEmitidoFecha().format(FECHA)).append(" a las ")
                .append(reporte.getEmitidoHora().format(HORA)).append("</div>")
                .append("<div><b>Por el usuario:</b> ").append(esc(reporte.getNombreUsuarioEmision())).append(" - ")
                .append(esc(reporte.getDniUsuarioEmision())).append("</div>")
                .append("<div><b>Función:</b> ").append(esc(reporte.getNombreFuncion())).append("</div>")
                .append("<div><b>Candidato:</b> ").append(esc(reporte.getNombreCandidato())).append("</div>")
                .append("<div><b>Empresa:</b> ").append(esc(reporte.getNombreEmpresa())).append("</div>")
                .append("<div><b>DNI:</b> ").append(esc(reporte.getDniCandidato())).append("</div>")
                .append("</div>");

        sb.append("<h2>Tabla de valores</h2>");
        sb.append("<table><tr><th>Competencia</th><th>Valor Requerido</th><th>Valor Obtenido</th>")
                .append("<th>Diferencia</th><th>Estado</th></tr>");
        List<FilaComparativaDTO> filas = new java.util.ArrayList<>(reporte.getFilasCompetencias());
        filas.add(reporte.getFilaTotal());
        for (FilaComparativaDTO f : filas) {
            sb.append(f.isTotal() ? "<tr class=\"total\">" : "<tr>")
                    .append("<td class=\"izq\">").append(esc(f.getNombreCompetencia())).append("</td><td>")
                    .append(num(f.getPuntajeRequerido())).append("</td><td>").append(num(f.getPuntajeObtenido()))
                    .append("</td><td>").append(String.format(Locale.forLanguageTag("es-AR"), "%+.2f", f.getDiferencia()))
                    .append("</td><td class=\"").append(f.isCumple() ? "ok\">&#10004;" : "no\">&#10006;")
                    .append("</td></tr>");
        }
        sb.append("</table>");

        sb.append("<div class=\"resultado ").append(reporte.isAprobado() ? "ap" : "nap").append("\">Resultado:<span>")
                .append(reporte.isAprobado() ? "APROBADO" : "NO APROBADO").append("</span></div>");

        sb.append("<h2>Gráfico comparativo</h2>");
        sb.append(graficoSvg(reporte.getFilasCompetencias()));
        sb.append("<div class=\"leyenda\"><span style=\"background:").append(COLOR_REQUERIDO).append("\"></span>Requerido")
                .append("<span style=\"background:").append(COLOR_OBTENIDO).append(";border:1px solid #9c9\"></span>Obtenido</div>");

        sb.append("<script>window.onload=function(){window.print();};</script></body></html>");
        return sb.toString();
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
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\" font-family=\"Arial\" font-size=\"11\">",
                ancho, alto, ancho, alto));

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

    private String num(double valor) {
        return String.format(Locale.forLanguageTag("es-AR"), "%.2f", valor);
    }

    private String esc(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
