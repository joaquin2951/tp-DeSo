package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDePuestos;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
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
import java.util.stream.Collectors;

/** Gestionar Puestos. */
@Component
@Scope("prototype")
public class PantallaBusquedaPuestoController implements Initializable {

    // Opción "sin filtro" del desplegable de empresas
    private static final String TODAS_LAS_EMPRESAS = "Todas";

    @FXML private Label lblAvatar;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombrePuesto;
    @FXML private ComboBox<String> drpEmpresa;
    @FXML private Button btnBuscar;
    @FXML private Button btnNuevo;
    @FXML private Button btnModificar;
    @FXML private Button btnEliminar;
    @FXML private Button btnSalir;
    @FXML private TableView<PuestoDTO> tblPuesto;
    @FXML private TableColumn<PuestoDTO, Void> colSeleccion;
    @FXML private TableColumn<PuestoDTO, String> colCodigo;
    @FXML private TableColumn<PuestoDTO, String> colPuesto;
    @FXML private TableColumn<PuestoDTO, String> colEmpresa;
    @FXML private TableColumn<PuestoDTO, String> colDescripcion;
    @FXML private TableColumn<PuestoDTO, String> colCompetencias;

    @Autowired
    private GestorDePuestos gestorDePuestos;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    // criterios de la última búsqueda, para refrescar la grilla después de un alta, modificación o baja
    private String ultimoCodigo = "";
    private String ultimoNombre = "";
    private String ultimaEmpresa = "";

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCodigo())));
        colPuesto.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colEmpresa.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreEmpresa()));
        colDescripcion.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescripcion() == null ? "" : c.getValue().getDescripcion()));
        colCompetencias.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCompetencias().stream()
                .map(this::detalleCompetencia).collect(Collectors.joining(", "))));

        // columna "Sel.": botón radial que refleja si la fila está seleccionada
        colSeleccion.setCellFactory(col -> new TableCell<PuestoDTO, Void>() {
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

        btnModificar.disableProperty().bind(tblPuesto.getSelectionModel().selectedItemProperty().isNull());
        btnEliminar.disableProperty().bind(tblPuesto.getSelectionModel().selectedItemProperty().isNull());

        recargarEmpresas();
        ejecutarBusqueda(); // al abrir se listan todos los puestos activos
    }

    private String detalleCompetencia(PuestoCompetenciaDTO c) {
        double minimo = c.getPuntajeMinimo();
        String texto = minimo == Math.rint(minimo) ? String.valueOf((int) minimo) : String.valueOf(minimo);
        return c.getNombreCompetencia() + " (" + texto + ")";
    }

    @FXML
    public void escucharClickBuscar() {
        ultimoCodigo = texto(txtCodigo);
        ultimoNombre = texto(txtNombrePuesto);
        String empresa = drpEmpresa.getValue();
        ultimaEmpresa = empresa == null || TODAS_LAS_EMPRESAS.equals(empresa) ? "" : empresa;
        ejecutarBusqueda();
    }

    @FXML
    public void escucharClickNuevo() {
        abrirFormulario(TipoModoFormulario.ALTA, null, btnNuevo, "Alta de puestos");
    }

    @FXML
    public void escucharClickModificar() {
        PuestoDTO seleccionado = tblPuesto.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;
        abrirFormulario(TipoModoFormulario.MODIFICACION, seleccionado, btnModificar, "Modificar puesto");
    }

    @FXML
    public void escucharClickEliminar() {
        PuestoDTO seleccionado = tblPuesto.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;

        if (!mostrarPopUpConfirmacion(seleccionado.getNombre())) {
            return; // Cancelar: no se elimina nada
        }

        ResultadoABM resultado;
        try {
            resultado = gestorDePuestos.bajaPuesto(seleccionado.getCodigo(),
                    sesionActual.getUsuarioLogueado().getIdUsuario());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo eliminar el puesto: " + e.getMessage());
            return;
        }

        if (resultado == ResultadoABM.EN_USO) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", "El puesto " + seleccionado.getNombre()
                    + " está siendo usado en la base de datos y no puede eliminarse"); // CU011 2.A
            return;
        }
        mostrarAviso(Alert.AlertType.INFORMATION, "Aviso",
                "Los datos del puesto " + seleccionado.getNombre() + " han sido eliminados del sistema.");
        recargarEmpresas();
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
    public boolean mostrarPopUpConfirmacion(String nombrePuesto) {
        ButtonType eliminar = new ButtonType("ELIMINAR", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("CANCELAR", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "Los datos del puesto " + nombrePuesto + " serán eliminados del sistema.", eliminar, cancelar);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText(null);
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        return respuesta.isPresent() && respuesta.get() == eliminar;
    }

    private void abrirFormulario(TipoModoFormulario modo, PuestoDTO datos, Button origen, String titulo) {
        try {
            navegador.abrirModal("/fxml/PantallaFormularioPuesto.fxml", titulo, origen,
                    (PantallaFormularioPuestoController formulario) -> formulario.inicializar(modo, datos));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir el formulario de puestos");
            return;
        }
        recargarEmpresas();
        ejecutarBusqueda(); // vuelve a la búsqueda y actualiza la grilla
    }

    // Recarga el desplegable (puede haber empresas nuevas) conservando la selección si todavía existe
    private void recargarEmpresas() {
        drpEmpresa.getItems().setAll(TODAS_LAS_EMPRESAS);
        drpEmpresa.getItems().addAll(gestorDePuestos.obtenerEmpresas());
        String elegida = TODAS_LAS_EMPRESAS;
        for (String e : drpEmpresa.getItems()) {
            if (e.equals(ultimaEmpresa)) {
                elegida = e;
            }
        }
        if (TODAS_LAS_EMPRESAS.equals(elegida)) {
            ultimaEmpresa = ""; // la empresa filtrada ya no tiene puestos activos
        }
        drpEmpresa.setValue(elegida);
    }

    private void ejecutarBusqueda() {
        tblPuesto.getItems().setAll(gestorDePuestos.buscarPuestosActivos(ultimoCodigo, ultimoNombre, ultimaEmpresa));
    }

    private String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
