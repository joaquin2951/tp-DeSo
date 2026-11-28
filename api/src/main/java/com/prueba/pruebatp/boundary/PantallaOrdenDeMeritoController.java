package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.EvaluacionDTO;
import com.prueba.pruebatp.DTO.PuestoOrdenMeritoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeOrdenDeMerito;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;

/** Emitir Orden de Mérito (selección del puesto). */
@Component
@Scope("prototype")
public class PantallaOrdenDeMeritoController implements Initializable {

    @FXML private Label lblAvatar;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombrePuesto;
    @FXML private TextField txtEmpresa;
    @FXML private Button btnBuscar;
    @FXML private Button btnEmitirOrdenDeMeritos;
    @FXML private Button btnCancelar;
    @FXML private TableView<PuestoOrdenMeritoDTO> tblPuestos;
    @FXML private TableColumn<PuestoOrdenMeritoDTO, String> colCodigo;
    @FXML private TableColumn<PuestoOrdenMeritoDTO, String> colPuesto;
    @FXML private TableColumn<PuestoOrdenMeritoDTO, String> colEmpresa;
    @FXML private TableColumn<PuestoOrdenMeritoDTO, String> colCandidatos;
    @FXML private TableColumn<PuestoOrdenMeritoDTO, String> colEvaluacionesCompleta;
    @FXML private TableColumn<PuestoOrdenMeritoDTO, Void> colSeleccion;

    @Autowired
    private GestorDeOrdenDeMerito gestorDeOrdenDeMerito;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCodigo())));
        colPuesto.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colEmpresa.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreEmpresa()));
        configurarColumnaLista(colCandidatos, PuestoOrdenMeritoDTO::getCandidatos);
        configurarColumnaLista(colEvaluacionesCompleta, PuestoOrdenMeritoDTO::getEvaluacionesCompletas);

        // columna "Sel.": botón radial que refleja si la fila está seleccionada
        colSeleccion.setCellFactory(col -> new TableCell<PuestoOrdenMeritoDTO, Void>() {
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

        // "Emitir Orden de Méritos" solo con un puesto seleccionado
        btnEmitirOrdenDeMeritos.disableProperty().bind(tblPuestos.getSelectionModel().selectedItemProperty().isNull());

        // se listan todos los puestos al abrir la pantalla; los filtros acotan la lista
        escucharClickBuscar();
    }

    /** Muestra los textos separados por coma. */
    private void configurarColumnaLista(TableColumn<PuestoOrdenMeritoDTO, String> columna,
                                        Function<PuestoOrdenMeritoDTO, List<String>> origen) {
        columna.setCellValueFactory(c -> new SimpleStringProperty(String.join(", ", origen.apply(c.getValue()))));
        columna.setCellFactory(col -> new TableCell<PuestoOrdenMeritoDTO, String>() {
            @Override
            protected void updateItem(String texto, boolean empty) {
                super.updateItem(texto, empty);
                if (empty || texto == null || texto.isEmpty()) {
                    setText(empty ? null : "-");
                    setTooltip(null);
                } else {
                    setText(texto);
                    setTooltip(new Tooltip(texto.replace(", ", "\n")));
                }
            }
        });
    }

    @FXML
    public void escucharClickBuscar() {
        try {
            tblPuestos.getItems().setAll(gestorDeOrdenDeMerito.buscarPuestosParaOrdenMerito(
                    texto(txtCodigo), texto(txtNombrePuesto), texto(txtEmpresa)));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudieron buscar los puestos.");
        }
    }

    @FXML
    public void escucharClickEmitirOrdenDeMeritos() {
        PuestoOrdenMeritoDTO puesto = tblPuestos.getSelectionModel().getSelectedItem();
        if (puesto == null) {
            return;
        }
        try {
            List<EvaluacionDTO> evaluaciones = gestorDeOrdenDeMerito.seleccionarEvaluaciones(puesto.getCodigo());

            if (evaluaciones.isEmpty()) {
                Alert alerta = new Alert(Alert.AlertType.INFORMATION);
                alerta.setTitle("Seleccionar Evaluaciones");
                alerta.setHeaderText("Puesto seleccionado: " + puesto.getNombre());
                alerta.setContentText("El puesto seleccionado no posee evaluaciones");
                alerta.initOwner(btnEmitirOrdenDeMeritos.getScene().getWindow());
                alerta.showAndWait();
                return;
            }

            navegador.<PantallaSeleccionEvaluacionesController>abrirDialogo(
                    "/fxml/PantallaSeleccionEvaluaciones.fxml", "Seleccionar Evaluaciones",
                    btnEmitirOrdenDeMeritos, c -> c.inicializar(puesto, evaluaciones));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir la selección de evaluaciones.");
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
