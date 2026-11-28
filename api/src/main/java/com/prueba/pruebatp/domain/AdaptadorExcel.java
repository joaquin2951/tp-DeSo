package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Adapta la exportación de la lista de candidatos al formato Excel (.xls). */
@Component
public class AdaptadorExcel implements Exportable {

    private static final String[] ENCABEZADOS =
            {"Apellido", "Nombre", "Tipo Documento", "Nro Documento", "Nro Candidato", "Clave de Ingreso"};

    @Override
    public void exportarListaCandidatos(List<ClavesCandidatoDTO> datos, String ruta) {
        try (HSSFWorkbook libro = new HSSFWorkbook();
             OutputStream salida = Files.newOutputStream(Path.of(ruta))) {

            Sheet hoja = libro.createSheet("Candidatos");

            Font negrita = libro.createFont();
            negrita.setBold(true);
            CellStyle estiloEncabezado = libro.createCellStyle();
            estiloEncabezado.setFont(negrita);

            Row encabezado = hoja.createRow(0);
            for (int i = 0; i < ENCABEZADOS.length; i++) {
                encabezado.createCell(i).setCellValue(ENCABEZADOS[i]);
                encabezado.getCell(i).setCellStyle(estiloEncabezado);
                hoja.setColumnWidth(i, 20 * 256); // ancho fijo (no depende de las fuentes del sistema)
            }

            int fila = 1;
            for (ClavesCandidatoDTO d : datos) {
                Row r = hoja.createRow(fila++);
                r.createCell(0).setCellValue(d.getApellido());
                r.createCell(1).setCellValue(d.getNombre());
                r.createCell(2).setCellValue(d.getTipoDocumento());
                r.createCell(3).setCellValue(d.getNroDocumento());
                r.createCell(4).setCellValue(d.getNroCandidato());
                r.createCell(5).setCellValue(d.getClaveAcceso());
            }

            libro.write(salida);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el archivo Excel en " + ruta, e);
        }
    }
}
