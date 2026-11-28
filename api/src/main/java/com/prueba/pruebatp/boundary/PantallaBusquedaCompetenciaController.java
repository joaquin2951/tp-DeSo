package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDeCompetencias;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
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
import java.util.Optional;
import java.util.ResourceBundle;

/** Gestionar Competencias. */
@Component
@Scope("prototype")
public class PantallaBusquedaCompetenciaController implements Initializable {

    @FXML private Label lblAvatar;
    @FXML private TextField txtNombreCompetencia;
    @FXML private Button btnBuscar;
    @FXML private Button btnNuevo;
    @FXML private Button btnModificar;
    @FXML private Button btnEliminar;
    @FXML private Button btnSalir;
    @FXML private TableView<CompetenciaDTO> tblCompetencia;
    @FXML private TableColumn<CompetenciaDTO, Void> colSeleccion;
    @FXML private TableColumn<CompetenciaDTO, String> colCodigo;
    @FXML private TableColumn<CompetenciaDTO, String> colNombre;
    @FXML private TableColumn<CompetenciaDTO, String> colTipo;
    @FXML private TableColumn<CompetenciaDTO, String> colDescripcion;

    @Autowired
    private GestorDeCompetencias gestorDeCompetencias;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    private String ultimoNombre = "";

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCodigo())));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colTipo.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getTipo() == null ? "" : etiquetaTipo(c.getValue())));
        colDescripcion.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescripcion() == null ? "" : c.getValue().getDescripcion()));

        // columna "Sel.": botón radial que refleja si la fila está seleccionada
        colSeleccion.setCellFactory(col -> new TableCell<CompetenciaDTO, Void>() {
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

        // Modificar y Eliminar solo con una competencia seleccionada
        btnModificar.disableProperty().bind(tblCompetencia.getSelectionModel().selectedItemProperty().isNull());
        btnEliminar.disableProperty().bind(tblCompetencia.getSelectionModel().selectedItemProperty().isNull());

        ejecutarBusqueda(); // al abrir se listan todas las competencias
    }

    private String etiquetaTipo(CompetenciaDTO dto) {
        return switch (dto.getTipo()) {
            case TECNICA -> "Técnica";
            case ACTITUDINAL -> "Actitudinal";
        };
    }

    @FXML
    public void escucharClickBuscar() {
        ultimoNombre = txtNombreCompetencia.getText() == null ? "" : txtNombreCompetencia.getText().trim();
        ejecutarBusqueda();
    }

    @FXML
    public void escucharClickNuevo() {
        abrirFormulario(TipoModoFormulario.ALTA, null, btnNuevo, "Alta de competencias");
    }

    @FXML
    public void escucharClickModificar() {
        CompetenciaDTO seleccionada = tblCompetencia.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;
        abrirFormulario(TipoModoFormulario.MODIFICACION, seleccionada, btnModificar, "Modificar competencia");
    }

    @FXML
    public void escucharClickEliminar() {
        CompetenciaDTO seleccionada = tblCompetencia.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;

        if (!mostrarPopUpConfirmacion(seleccionada.getNombre())) {
            return; // Cancelar: no se elimina nada
        }

        ResultadoABM resultado;
        try {
            resultado = gestorDeCompetencias.bajaCompetencia(seleccionada.getCodigo(),
                    sesionActual.getUsuarioLogueado().getIdUsuario());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo eliminar la competencia: " + e.getMessage());
            return;
        }

        if (resultado == ResultadoABM.EN_USO) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", "La competencia " + seleccionada.getNombre()
                    + " está siendo usada en la base de datos y no puede eliminarse"); // CU015 2.A
            return;
        }
        mostrarAviso(Alert.AlertType.INFORMATION, "Aviso",
                "Los datos de la competencia " + seleccionada.getNombre() + " han sido eliminados del sistema.");
        ejecutarBusqueda();
    }

    @FXML
    public void escucharClickSalir() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaPrincipal.fxml", "Capital Humano - Panel Principal", btnSalir);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo volver a la pantalla principal");
        }
    }

    // devuelve true si el consultor confirma la eliminación
    public boolean mostrarPopUpConfirmacion(String nombreCompetencia) {
        ButtonType eliminar = new ButtonType("ELIMINAR", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("CANCELAR", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "Los datos de la competencia " + nombreCompetencia + " serán eliminados del sistema.",
                eliminar, cancelar);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText(null);
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        return respuesta.isPresent() && respuesta.get() == eliminar;
    }


    private void abrirFormulario(TipoModoFormulario modo, CompetenciaDTO datos, Button origen, String titulo) {
        try {
            navegador.abrirModal("/fxml/PantallaFormularioCompetencia.fxml", titulo, origen,
                    (PantallaFormularioCompetenciaController formulario) -> formulario.inicializar(modo, datos));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir el formulario de competencias");
            return;
        }
        ejecutarBusqueda(); // vuelve a la búsqueda y actualiza la grilla
    }

    private void ejecutarBusqueda() {
        tblCompetencia.getItems().setAll(gestorDeCompetencias.buscarCompetenciasActivas(ultimoNombre));
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
