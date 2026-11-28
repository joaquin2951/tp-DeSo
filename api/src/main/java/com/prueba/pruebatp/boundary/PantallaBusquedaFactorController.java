package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.FactorDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDeFactores;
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
import java.util.Optional;
import java.util.ResourceBundle;

/** Gestionar Factores. */
@Component
@Scope("prototype")
public class PantallaBusquedaFactorController implements Initializable {

    // Opciones "sin filtro" de los desplegables (código 0 = no filtra)
    private static final CompetenciaDTO TODAS_LAS_COMPETENCIAS = new CompetenciaDTO(0, "Todas", "");
    private static final FactorDTO TODOS_LOS_FACTORES = new FactorDTO(0, "Todos", "", "", 0, 0);

    @FXML private Label lblAvatar;
    @FXML private ComboBox<CompetenciaDTO> drpNombreCompetencia;
    @FXML private ComboBox<FactorDTO> drpNombreFactor;
    @FXML private Button btnBuscar;
    @FXML private Button btnNuevo;
    @FXML private Button btnModificar;
    @FXML private Button btnEliminar;
    @FXML private Button btnSalir;
    @FXML private TableView<FactorDTO> tblFactor;
    @FXML private TableColumn<FactorDTO, Void> colSeleccion;
    @FXML private TableColumn<FactorDTO, String> colCompetencia;
    @FXML private TableColumn<FactorDTO, String> colOrden;
    @FXML private TableColumn<FactorDTO, String> colCodigo;
    @FXML private TableColumn<FactorDTO, String> colFactor;
    @FXML private TableColumn<FactorDTO, String> colDescripcion;
    @FXML private TableColumn<FactorDTO, String> colPreguntas;

    @Autowired
    private GestorDeFactores gestorDeFactores;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    // criterios de la última búsqueda, para refrescar la grilla después de un alta, modificación o baja
    private int ultimaCompetencia = 0;
    private int ultimoFactor = 0;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        drpNombreCompetencia.setConverter(new StringConverter<CompetenciaDTO>() {
            @Override public String toString(CompetenciaDTO c) { return c == null ? "" : c.getNombre(); }
            @Override public CompetenciaDTO fromString(String s) { return null; }
        });
        drpNombreFactor.setConverter(new StringConverter<FactorDTO>() {
            @Override public String toString(FactorDTO f) { return f == null ? "" : f.getNombre(); }
            @Override public FactorDTO fromString(String s) { return null; }
        });

        colCompetencia.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompetencia()));
        colOrden.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getNroOrden())));
        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCodigo())));
        colFactor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colDescripcion.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescripcion() == null ? "" : c.getValue().getDescripcion()));
        colPreguntas.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getCantidadPreguntas())));

        // columna "Sel.": botón radial que refleja si la fila está seleccionada
        colSeleccion.setCellFactory(col -> new TableCell<FactorDTO, Void>() {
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

        btnModificar.disableProperty().bind(tblFactor.getSelectionModel().selectedItemProperty().isNull());
        btnEliminar.disableProperty().bind(tblFactor.getSelectionModel().selectedItemProperty().isNull());

        drpNombreCompetencia.getItems().setAll(TODAS_LAS_COMPETENCIAS);
        drpNombreCompetencia.getItems().addAll(gestorDeFactores.obtenerCompetencias());
        drpNombreCompetencia.setValue(TODAS_LAS_COMPETENCIAS); // dispara escucharCambioCompetencia

        ejecutarBusqueda(); // al abrir se listan todos los factores
    }

    @FXML
    public void escucharCambioCompetencia() {
        CompetenciaDTO competencia = drpNombreCompetencia.getValue();
        drpNombreFactor.getItems().setAll(TODOS_LOS_FACTORES);
        if (competencia != null && competencia.getCodigo() != 0) {
            drpNombreFactor.getItems().addAll(gestorDeFactores.buscarFactoresActivos(competencia.getCodigo(), 0));
        }
        drpNombreFactor.setValue(TODOS_LOS_FACTORES);
    }

    @FXML
    public void escucharClickBuscar() {
        CompetenciaDTO competencia = drpNombreCompetencia.getValue();
        FactorDTO factor = drpNombreFactor.getValue();
        ultimaCompetencia = competencia == null ? 0 : competencia.getCodigo();
        ultimoFactor = factor == null ? 0 : factor.getCodigo();
        ejecutarBusqueda();
    }

    @FXML
    public void escucharClickNuevo() {
        abrirFormulario(TipoModoFormulario.ALTA, null, btnNuevo, "Alta de factores");
    }

    @FXML
    public void escucharClickModificar() {
        FactorDTO seleccionado = tblFactor.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;
        abrirFormulario(TipoModoFormulario.MODIFICACION, seleccionado, btnModificar, "Modificar factor");
    }

    @FXML
    public void escucharClickEliminar() {
        FactorDTO seleccionado = tblFactor.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;

        if (!mostrarPopUpConfirmacion(seleccionado)) {
            return; // Cancelar: no se elimina nada
        }
        try {
            gestorDeFactores.bajaFactor(seleccionado.getCodigo(), sesionActual.getUsuarioLogueado().getIdUsuario());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo eliminar el factor: " + e.getMessage());
            return;
        }
        mostrarAviso(Alert.AlertType.INFORMATION, "Aviso",
                "Los datos del factor " + seleccionado.getNombre() + " han sido eliminados del sistema.");
        actualizarFiltroFactores();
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
    public boolean mostrarPopUpConfirmacion(FactorDTO factor) {
        String texto = "Los datos del factor " + factor.getNombre() + " y sus preguntas serán eliminados del sistema."; // CU019
        ButtonType eliminar = new ButtonType("ELIMINAR", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("CANCELAR", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION, texto, eliminar, cancelar);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText(null);
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        return respuesta.isPresent() && respuesta.get() == eliminar;
    }


    private void abrirFormulario(TipoModoFormulario modo, FactorDTO datos, Button origen, String titulo) {
        try {
            navegador.abrirModal("/fxml/PantallaFormularioFactor.fxml", titulo, origen,
                    (PantallaFormularioFactorController formulario) -> formulario.inicializar(modo, datos));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir el formulario de factores");
            return;
        }
        actualizarFiltroFactores();
        ejecutarBusqueda(); // vuelve a la búsqueda y actualiza la grilla
    }

    // Recarga el desplegable de factores (puede haber factores nuevos o dados de baja) sin perder la selección
    private void actualizarFiltroFactores() {
        CompetenciaDTO competencia = drpNombreCompetencia.getValue();
        if (competencia == null || competencia.getCodigo() == 0) {
            return;
        }
        drpNombreFactor.getItems().setAll(TODOS_LOS_FACTORES);
        drpNombreFactor.getItems().addAll(gestorDeFactores.buscarFactoresActivos(competencia.getCodigo(), 0));
        FactorDTO elegido = TODOS_LOS_FACTORES;
        for (FactorDTO f : drpNombreFactor.getItems()) {
            if (f.getCodigo() == ultimoFactor) {
                elegido = f;
            }
        }
        if (elegido == TODOS_LOS_FACTORES) {
            ultimoFactor = 0; // el factor filtrado ya no existe
        }
        drpNombreFactor.setValue(elegido);
    }

    private void ejecutarBusqueda() {
        tblFactor.getItems().setAll(gestorDeFactores.buscarFactoresActivos(ultimaCompetencia, ultimoFactor));
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
