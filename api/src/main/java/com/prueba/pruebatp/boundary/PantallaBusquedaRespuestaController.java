package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDeRespuestaDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorOpcionesDeRespuestas;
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
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/** Gestionar Opciones de Respuesta. */
@Component
@Scope("prototype")
public class PantallaBusquedaRespuestaController implements Initializable {

    // Opción "sin filtro" del desplegable (id 0 = no filtra)
    private static final OpcionDeRespuestaDTO TODAS = new OpcionDeRespuestaDTO(0, "Todas", "", List.of());

    @FXML private Label lblAvatar;
    @FXML private ComboBox<OpcionDeRespuestaDTO> drpNombreOpcionRespuesta;
    @FXML private Button btnBuscar;
    @FXML private Button btnNuevo;
    @FXML private Button btnModificar;
    @FXML private Button btnEliminar;
    @FXML private Button btnSalir;
    @FXML private TableView<OpcionDeRespuestaDTO> tblOpcionRespuesta;
    @FXML private TableColumn<OpcionDeRespuestaDTO, Void> colSeleccion;
    @FXML private TableColumn<OpcionDeRespuestaDTO, String> colNombre;
    @FXML private TableColumn<OpcionDeRespuestaDTO, String> colDescripcion;
    @FXML private TableColumn<OpcionDeRespuestaDTO, String> colItems;
    @FXML private TableColumn<OpcionDeRespuestaDTO, String> colPreguntas;

    @Autowired
    private GestorOpcionesDeRespuestas gestorOpciones;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    private int ultimoFiltro = 0;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        drpNombreOpcionRespuesta.setConverter(new StringConverter<OpcionDeRespuestaDTO>() {
            @Override public String toString(OpcionDeRespuestaDTO o) { return o == null ? "" : o.getNombre(); }
            @Override public OpcionDeRespuestaDTO fromString(String s) { return null; }
        });

        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colDescripcion.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescripcion() == null ? "" : c.getValue().getDescripcion()));
        colItems.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getItems().stream()
                .map(ItemOpcionDTO::getDescripcion).collect(Collectors.joining("  |  "))));
        colPreguntas.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getCantidadPreguntas())));

        // columna "Sel.": botón radial que refleja si la fila está seleccionada
        colSeleccion.setCellFactory(col -> new TableCell<OpcionDeRespuestaDTO, Void>() {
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

        btnModificar.disableProperty().bind(tblOpcionRespuesta.getSelectionModel().selectedItemProperty().isNull());
        btnEliminar.disableProperty().bind(tblOpcionRespuesta.getSelectionModel().selectedItemProperty().isNull());

        recargarFiltro();
        ejecutarBusqueda(); // al abrir se listan todas las opciones de respuesta
    }

    @FXML
    public void escucharClickBuscar() {
        OpcionDeRespuestaDTO elegida = drpNombreOpcionRespuesta.getValue();
        ultimoFiltro = elegida == null ? 0 : elegida.getIdOpcionDeRespuesta();
        ejecutarBusqueda();
    }

    @FXML
    public void escucharClickNuevo() {
        abrirFormulario(TipoModoFormulario.ALTA, null, btnNuevo, "Alta de opciones de respuesta");
    }

    @FXML
    public void escucharClickModificar() {
        OpcionDeRespuestaDTO seleccionada = tblOpcionRespuesta.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;
        abrirFormulario(TipoModoFormulario.MODIFICACION, seleccionada, btnModificar, "Modificar opción de respuesta");
    }

    @FXML
    public void escucharClickEliminar() {
        OpcionDeRespuestaDTO seleccionada = tblOpcionRespuesta.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;

        if (!mostrarPopUpConfirmacion(seleccionada.getNombre())) {
            return; // Cancelar: no se elimina nada
        }

        ResultadoABM resultado;
        try {
            resultado = gestorOpciones.bajaOpcion(seleccionada.getIdOpcionDeRespuesta(),
                    sesionActual.getUsuarioLogueado().getIdUsuario());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo eliminar la opción de respuesta: " + e.getMessage());
            return;
        }

        if (resultado == ResultadoABM.EN_USO) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", "La opción de respuesta " + seleccionada.getNombre()
                    + " está siendo usada en la base de datos y no puede eliminarse"); // CU031 2.A
            ejecutarBusqueda();
            return;
        }
        mostrarAviso(Alert.AlertType.INFORMATION, "Aviso", "Los datos de la opción de respuesta "
                + seleccionada.getNombre() + " han sido eliminados del sistema.");
        recargarFiltro();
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
    public boolean mostrarPopUpConfirmacion(String nombre) {
        ButtonType eliminar = new ButtonType("ELIMINAR", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("CANCELAR", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "Los datos de la opción de respuesta " + nombre + " serán eliminados del sistema.",
                eliminar, cancelar);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText(null);
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        return respuesta.isPresent() && respuesta.get() == eliminar;
    }

    private void abrirFormulario(TipoModoFormulario modo, OpcionDeRespuestaDTO datos, Button origen, String titulo) {
        try {
            navegador.abrirModal("/fxml/PantallaFormularioRespuesta.fxml", titulo, origen,
                    (PantallaFormularioRespuestaController formulario) -> formulario.inicializar(modo, datos));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir el formulario de opciones de respuesta");
            return;
        }
        recargarFiltro();
        ejecutarBusqueda(); // vuelve a la búsqueda y actualiza la grilla
    }

    // Recarga el desplegable (puede haber opciones nuevas o dadas de baja) conservando la selección si existe
    private void recargarFiltro() {
        drpNombreOpcionRespuesta.getItems().setAll(TODAS);
        drpNombreOpcionRespuesta.getItems().addAll(gestorOpciones.buscarOpcionesActivas(""));
        OpcionDeRespuestaDTO elegida = TODAS;
        for (OpcionDeRespuestaDTO o : drpNombreOpcionRespuesta.getItems()) {
            if (o.getIdOpcionDeRespuesta() == ultimoFiltro) {
                elegida = o;
            }
        }
        if (elegida == TODAS) {
            ultimoFiltro = 0; // la opción filtrada ya no existe
        }
        drpNombreOpcionRespuesta.setValue(elegida);
    }

    private void ejecutarBusqueda() {
        List<OpcionDeRespuestaDTO> todas = gestorOpciones.buscarOpcionesActivas("");
        tblOpcionRespuesta.getItems().setAll(todas.stream()
                .filter(o -> ultimoFiltro == 0 || o.getIdOpcionDeRespuesta() == ultimoFiltro)
                .toList());
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
