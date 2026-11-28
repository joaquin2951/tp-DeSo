package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.FilaComparativaDTO;
import com.prueba.pruebatp.DTO.ReporteComparativoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeReporte;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

/** Reporte de Candidato (grilla y gráfico) */
@Component
@Scope("prototype")
public class PantallaReporteDeCandidatoController implements Initializable {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String TILDE = "✔";
    private static final String CRUZ = "✖";

    @FXML private Label lblAvatar;
    @FXML private Label lblEmitido;
    @FXML private Label lblEmitidoPor;
    @FXML private Label lblFuncion;
    @FXML private Label lblEmpresa;
    @FXML private Label lblNombreCandidato;
    @FXML private Label lblDniCandidato;
    @FXML private Label lblResultado;
    @FXML private HBox boxResultado;

    @FXML private TableView<FilaComparativaDTO> tblComparativa;
    @FXML private TableColumn<FilaComparativaDTO, String> colCompetencia;
    @FXML private TableColumn<FilaComparativaDTO, String> colRequerido;
    @FXML private TableColumn<FilaComparativaDTO, String> colObtenido;
    @FXML private TableColumn<FilaComparativaDTO, String> colDiferencia;
    @FXML private TableColumn<FilaComparativaDTO, String> colEstado;

    @FXML private BarChart<Number, String> grfComparativo;
    @FXML private NumberAxis ejeValores;

    @FXML private Button btnImprimir;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDeReporte gestorDeReporte;
    @Autowired
    private SesionActual sesionActual;

    private ReporteComparativoDTO datosReporte;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        colCompetencia.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompetencia()));
        colRequerido.setCellValueFactory(c -> new SimpleStringProperty(formato(c.getValue().getPuntajeRequerido())));
        colObtenido.setCellValueFactory(c -> new SimpleStringProperty(formato(c.getValue().getPuntajeObtenido())));
        colDiferencia.setCellValueFactory(c -> new SimpleStringProperty(formatoConSigno(c.getValue().getDiferencia())));
        colEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isCumple() ? TILDE : CRUZ));

        // Estado: tilde verde si Obtenido >= Requerido, si no cruz roja
        colEstado.setCellFactory(col -> new TableCell<FilaComparativaDTO, String>() {
            @Override
            protected void updateItem(String icono, boolean empty) {
                super.updateItem(icono, empty);
                getStyleClass().removeAll("estado-cumple", "estado-no-cumple");
                if (empty || icono == null) {
                    setText(null);
                } else {
                    setText(icono);
                    getStyleClass().add(TILDE.equals(icono) ? "estado-cumple" : "estado-no-cumple");
                }
            }
        });

        // la fila TOTAL se destaca
        tblComparativa.setRowFactory(t -> new TableRow<FilaComparativaDTO>() {
            @Override
            protected void updateItem(FilaComparativaDTO fila, boolean empty) {
                super.updateItem(fila, empty);
                getStyleClass().remove("fila-total");
                if (!empty && fila != null && fila.isTotal()) {
                    getStyleClass().add("fila-total");
                }
            }
        });

        grfComparativo.setAnimated(false);
    }

    public void inicializar(ReporteComparativoDTO datosReporte) {
        this.datosReporte = datosReporte;

        lblEmitido.setText(datosReporte.getEmitidoFecha().format(FECHA) + " a las "
                + datosReporte.getEmitidoHora().format(HORA));
        lblEmitidoPor.setText(datosReporte.getNombreUsuarioEmision() + " - " + datosReporte.getDniUsuarioEmision());
        lblFuncion.setText(datosReporte.getNombreFuncion());
        lblEmpresa.setText(datosReporte.getNombreEmpresa());
        lblNombreCandidato.setText(datosReporte.getNombreCandidato());
        lblDniCandidato.setText(datosReporte.getDniCandidato());

        lblResultado.setText(datosReporte.isAprobado() ? "APROBADO" : "NO APROBADO");
        boxResultado.getStyleClass().removeAll("aprobado", "no-aprobado");
        boxResultado.getStyleClass().add(datosReporte.isAprobado() ? "aprobado" : "no-aprobado");

        renderizarTablaComparativa(datosReporte);
    }

    // grilla (con la fila TOTAL) y gráfico de barras horizontales: requerido vs obtenido por competencia
    private void renderizarTablaComparativa(ReporteComparativoDTO datos) {
        List<FilaComparativaDTO> filas = new ArrayList<>(datos.getFilasCompetencias());
        filas.add(datos.getFilaTotal());
        tblComparativa.getItems().setAll(filas);

        XYChart.Series<Number, String> requerido = new XYChart.Series<>();
        requerido.setName("Requerido");
        XYChart.Series<Number, String> obtenido = new XYChart.Series<>();
        obtenido.setName("Obtenido");

        // el eje de categorías vertical dibuja la primera categoría abajo: se cargan al revés para que la
        // primera competencia quede arriba, como en la tabla
        double maximo = 10;
        List<FilaComparativaDTO> competencias = datos.getFilasCompetencias();
        for (int i = competencias.size() - 1; i >= 0; i--) {
            FilaComparativaDTO f = competencias.get(i);
            requerido.getData().add(barra(f.getNombreCompetencia(), f.getPuntajeRequerido(), "etiqueta-barra-requerido"));
            obtenido.getData().add(barra(f.getNombreCompetencia(), f.getPuntajeObtenido(), "etiqueta-barra-obtenido"));
            maximo = Math.max(maximo, Math.max(f.getPuntajeRequerido(), f.getPuntajeObtenido()));
        }
        ejeValores.setUpperBound(Math.ceil(maximo));
        grfComparativo.getData().setAll(requerido, obtenido);
    }

    // barra con el valor escrito en su extremo derecho
    private XYChart.Data<Number, String> barra(String competencia, double valor, String estiloEtiqueta) {
        XYChart.Data<Number, String> dato = new XYChart.Data<>(valor, competencia);
        Label etiqueta = new Label(formatoCorto(valor));
        etiqueta.getStyleClass().add(estiloEtiqueta);
        etiqueta.setMinWidth(0);
        StackPane nodo = new StackPane(etiqueta);
        nodo.setMinWidth(0);
        StackPane.setAlignment(etiqueta, Pos.CENTER_RIGHT);
        dato.setNode(nodo);
        return dato;
    }

    @FXML
    public void escucharClickImprimir() {
        try {
            gestorDeReporte.imprimirReporteComparativo(datosReporte);
        } catch (Exception e) {
            e.printStackTrace();
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("Error");
            alerta.setHeaderText(null);
            alerta.setContentText("No se pudo imprimir el reporte: " + e.getMessage());
            alerta.showAndWait();
            return;
        }

        Alert exito = new Alert(Alert.AlertType.INFORMATION,
                "El reporte del candidato " + datosReporte.getNombreCandidato() + " para la función "
                        + datosReporte.getNombreFuncion() + " ha sido impreso correctamente.",
                new ButtonType("Entendido"));
        exito.setTitle("Impresión Exitosa");
        exito.setHeaderText(null);
        exito.showAndWait();
    }

    @FXML
    public void escucharClickCancelar() {
        ((Stage) btnCancelar.getScene().getWindow()).close(); // vuelve al paso 5 (lista de candidatos)
    }

    private String formato(double valor) {
        return String.format(Locale.forLanguageTag("es-AR"), "%.2f", valor);
    }

    private String formatoConSigno(double valor) {
        return String.format(Locale.forLanguageTag("es-AR"), "%+.2f", valor);
    }

    private String formatoCorto(double valor) {
        return valor == Math.rint(valor) ? String.valueOf((long) valor)
                : String.format(Locale.forLanguageTag("es-AR"), "%.1f", valor);
    }
}
