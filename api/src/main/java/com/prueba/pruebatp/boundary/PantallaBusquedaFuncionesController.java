package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CandidatoEvaluadoDTO;
import com.prueba.pruebatp.DTO.FuncionEvaluadaDTO;
import com.prueba.pruebatp.DTO.ReporteComparativoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeReporte;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

/** Emitir Reporte Comparativo (búsqueda de la función y del candidato). */
@Component
@Scope("prototype")
public class PantallaBusquedaFuncionesController implements Initializable {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final String MSG027_01 = "No ha seleccionado ningún candidato. Para continuar, seleccione un candidato "
            + "de la grilla de Candidatos Evaluados.";

    @FXML private Label lblAvatar;
    @FXML private TextField txtNombreFuncion;
    @FXML private TextField txtNombreEmpresa;
    @FXML private Button btnBuscar;
    @FXML private Button btnBuscarCandidatos;
    @FXML private Button btnComparar;
    @FXML private Button btnCancelar;
    @FXML private Label lblFuncionSeleccionada;

    @FXML private TableView<FuncionEvaluadaDTO> tblFunciones;
    @FXML private TableColumn<FuncionEvaluadaDTO, String> colCodigo;
    @FXML private TableColumn<FuncionEvaluadaDTO, String> colFuncion;
    @FXML private TableColumn<FuncionEvaluadaDTO, String> colEmpresa;
    @FXML private TableColumn<FuncionEvaluadaDTO, String> colCantidad;
    @FXML private TableColumn<FuncionEvaluadaDTO, Void> colSeleccionFuncion;

    @FXML private TableView<CandidatoEvaluadoDTO> tblCandidatosAEvaluar;
    @FXML private TableColumn<CandidatoEvaluadoDTO, String> colApellido;
    @FXML private TableColumn<CandidatoEvaluadoDTO, String> colNombre;
    @FXML private TableColumn<CandidatoEvaluadoDTO, String> colTipoDoc;
    @FXML private TableColumn<CandidatoEvaluadoDTO, String> colDocumento;
    @FXML private TableColumn<CandidatoEvaluadoDTO, String> colNroCandidato;
    @FXML private TableColumn<CandidatoEvaluadoDTO, String> colFechaFinalizacion;
    @FXML private TableColumn<CandidatoEvaluadoDTO, Void> colSeleccionCandidato;

    @Autowired
    private GestorDeReporte gestorDeReporte;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCodigo())));
        colFuncion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colEmpresa.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreEmpresa()));
        colCantidad.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getCantidadCandidatosEvaluados())));
        configurarColumnaRadio(colSeleccionFuncion);

        colApellido.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getApellido()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colTipoDoc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipoDocumento()));
        colDocumento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNroDocumento()));
        colNroCandidato.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getNroCandidato())));
        colFechaFinalizacion.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getFechaFinalizacion() == null ? "-" : c.getValue().getFechaFinalizacion().format(FECHA)));
        configurarColumnaRadio(colSeleccionCandidato);

        tblCandidatosAEvaluar.setPlaceholder(new Label("Seleccione una función y presione \"Buscar candidatos\"."));

        // "Buscar candidatos" solo con una función seleccionada; al cambiar de función se limpia la lista de candidatos
        btnBuscarCandidatos.disableProperty().bind(tblFunciones.getSelectionModel().selectedItemProperty().isNull());
        tblFunciones.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            tblCandidatosAEvaluar.getItems().clear();
            lblFuncionSeleccionada.setText(actual == null ? "" : "PARA LA FUNCIÓN " + actual.getNombre().toUpperCase()
                    + " (" + actual.getNombreEmpresa() + ")");
        });

        // se listan todas las funciones con candidatos evaluados al abrir; los filtros acotan la lista
        escucharClickBuscar();
    }

    // columna "Sel.": botón radial que refleja si la fila está seleccionada
    private <T> void configurarColumnaRadio(TableColumn<T, Void> columna) {
        columna.setCellFactory(col -> new TableCell<T, Void>() {
            private final RadioButton radio = new RadioButton();
            {
                radio.setMouseTransparent(true);
                radio.setFocusTraversable(false);
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                radio.selectedProperty().unbind();
                if (empty || getTableRow() == null) {
                    radio.setSelected(false);
                    setGraphic(null);
                } else {
                    radio.selectedProperty().bind(getTableRow().selectedProperty());
                    setGraphic(radio);
                }
            }
        });
    }

    @FXML
    public void escucharClickBuscar() {
        try {
            tblFunciones.getItems().setAll(gestorDeReporte.buscarFuncionesConCandidatosEvaluados(
                    texto(txtNombreFuncion), texto(txtNombreEmpresa)));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudieron buscar las funciones.");
        }
    }

    @FXML
    public void escucharClickBuscarCandidatos() {
        FuncionEvaluadaDTO funcion = tblFunciones.getSelectionModel().getSelectedItem();
        if (funcion == null) return;
        try {
            tblCandidatosAEvaluar.getItems().setAll(gestorDeReporte.obtenerCandidatosEvaluados(funcion.getCodigo()));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudieron buscar los candidatos evaluados.");
        }
    }

    @FXML
    public void escucharClickComparar() {
        CandidatoEvaluadoDTO candidato = tblCandidatosAEvaluar.getSelectionModel().getSelectedItem();
        if (candidato == null) {
            Alert aviso = new Alert(Alert.AlertType.WARNING, MSG027_01, new ButtonType("Entendido"));
            aviso.setTitle("Aviso");
            aviso.setHeaderText(null);
            aviso.showAndWait();
            return;
        }
        try {
            ReporteComparativoDTO reporte = gestorDeReporte.generarReporteComparativo(
                    candidato.getIdCuestionario(), sesionActual.getUsuarioLogueado().getIdUsuario());
            navegador.abrirModal("/fxml/PantallaReporteDeCandidato.fxml", "Reporte comparativo", btnComparar,
                    (PantallaReporteDeCandidatoController pantalla) -> pantalla.inicializar(reporte));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo generar el reporte comparativo: " + e.getMessage());
        }
    }

    @FXML
    public void escucharClickCancelar() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaPrincipal.fxml", "Capital Humano - Panel Principal", btnCancelar);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo volver a la pantalla principal");
        }
    }

    private String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
