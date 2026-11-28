package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.FactorDTO;
import com.prueba.pruebatp.DTO.PreguntaDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDePreguntas;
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
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/** Gestionar Preguntas. */
@Component
@Scope("prototype")
public class PantallaBusquedaPreguntaController implements Initializable {

    // Opciones "sin filtro" de los desplegables (código 0 = no filtra)
    private static final CompetenciaDTO TODAS_LAS_COMPETENCIAS = new CompetenciaDTO(0, "Todas", "");
    private static final FactorDTO TODOS_LOS_FACTORES = new FactorDTO(0, "Todos", "", "", 0, 0);

    @FXML private Label lblAvatar;
    @FXML private ComboBox<CompetenciaDTO> drpCompetencia;
    @FXML private ComboBox<FactorDTO> drpFactor;
    @FXML private TextField txtNombrePregunta;
    @FXML private Button btnBuscar;
    @FXML private Button btnNuevo;
    @FXML private Button btnModificar;
    @FXML private Button btnEliminar;
    @FXML private Button btnSalir;
    @FXML private TableView<PreguntaDTO> tblPreguntas;
    @FXML private TableColumn<PreguntaDTO, Void> colSeleccion;
    @FXML private TableColumn<PreguntaDTO, String> colCompetencia;
    @FXML private TableColumn<PreguntaDTO, String> colFactor;
    @FXML private TableColumn<PreguntaDTO, String> colPregunta;

    @Autowired
    private GestorDePreguntas gestorDePreguntas;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    // criterios de la última búsqueda, para refrescar la grilla después de un alta o una baja
    private boolean hayBusqueda = false;
    private Integer ultimaCompetencia;
    private Integer ultimoFactor;
    private String ultimoNombre = "";

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        drpCompetencia.setConverter(new StringConverter<CompetenciaDTO>() {
            @Override public String toString(CompetenciaDTO c) { return c == null ? "" : c.getNombre(); }
            @Override public CompetenciaDTO fromString(String s) { return null; }
        });
        drpFactor.setConverter(new StringConverter<FactorDTO>() {
            @Override public String toString(FactorDTO f) { return f == null ? "" : f.getNombre(); }
            @Override public FactorDTO fromString(String s) { return null; }
        });

        colCompetencia.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompetencia()));
        colFactor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreFactor()));
        colPregunta.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));

        // columna "Sel.": botón radial que refleja si la fila está seleccionada
        colSeleccion.setCellFactory(col -> new TableCell<PreguntaDTO, Void>() {
            private final RadioButton radio = new RadioButton();
            {
                radio.setMouseTransparent(true); // el clic lo recibe la fila y la selecciona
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

        // Modificar y Eliminar solo con una pregunta seleccionada
        btnModificar.disableProperty().bind(tblPreguntas.getSelectionModel().selectedItemProperty().isNull());
        btnEliminar.disableProperty().bind(tblPreguntas.getSelectionModel().selectedItemProperty().isNull());

        inicializar();
    }

    public void inicializar() {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        drpCompetencia.getItems().setAll(TODAS_LAS_COMPETENCIAS);
        drpCompetencia.getItems().addAll(gestorDePreguntas.obtenerCompetencias());
        drpCompetencia.setValue(TODAS_LAS_COMPETENCIAS); // dispara escucharCambioCompetencia
        txtNombrePregunta.clear();
        tblPreguntas.getItems().clear();
        hayBusqueda = false;
    }

    @FXML
    public void escucharCambioCompetencia() {
        CompetenciaDTO competencia = drpCompetencia.getValue();
        drpFactor.getItems().setAll(TODOS_LOS_FACTORES);
        if (competencia != null && competencia.getCodigo() != 0) {
            drpFactor.getItems().addAll(gestorDePreguntas.obtenerFactoresPorCompetencia(competencia.getCodigo()));
        }
        drpFactor.setValue(TODOS_LOS_FACTORES);
    }

    @FXML
    public void escucharClickBuscar() {
        Integer codigoCompetencia = codigoFiltro(drpCompetencia.getValue());
        Integer codigoFactor = codigoFiltro(drpFactor.getValue());
        String nombre = txtNombrePregunta.getText() == null ? "" : txtNombrePregunta.getText().trim();

        // "Opcional si alguno de los otros filtros está completo": al menos un criterio
        if (codigoCompetencia == null && codigoFactor == null && nombre.isEmpty()) {
            mostrarAviso(Alert.AlertType.WARNING, "Búsqueda",
                    "Debe ingresar al menos un criterio de búsqueda."); // MSG020_06
            return;
        }

        ultimaCompetencia = codigoCompetencia;
        ultimoFactor = codigoFactor;
        ultimoNombre = nombre;
        hayBusqueda = true;
        ejecutarBusqueda();
    }

    @FXML
    public void escucharClickNuevo() {
        try {
            navegador.abrirModal("/fxml/PantallaFormularioPregunta.fxml", "Alta de preguntas", btnNuevo,
                    (PantallaFormularioPreguntaController formulario) ->
                            formulario.inicializar(TipoModoFormulario.ALTA, null)); // CU021
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir la pantalla de alta de preguntas");
            return;
        }
        refrescarGrilla();
    }

    @FXML
    public void escucharClickModificar() {
        PreguntaDTO seleccionada = tblPreguntas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;
        try {
            navegador.abrirModal("/fxml/PantallaFormularioPregunta.fxml", "Modificar pregunta", btnModificar,
                    (PantallaFormularioPreguntaController formulario) ->
                            formulario.inicializar(TipoModoFormulario.MODIFICACION, seleccionada)); // CU022
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir la pantalla de modificación de preguntas");
            return;
        }
        refrescarGrilla();
    }

    //Dar de baja pregunta
    @FXML
    public void escucharClickEliminar() {
        PreguntaDTO seleccionada = tblPreguntas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;

        ButtonType eliminar = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "Los datos de la pregunta " + seleccionada.getNombre() + " serán eliminados del sistema.",
                eliminar, cancelar);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText(null);

        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isEmpty() || respuesta.get() != eliminar) {
            return; // Cancelar: el CU termina
        }

        try {
            gestorDePreguntas.bajaPregunta(seleccionada.getIdPregunta(), idUsuarioLogueado());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo eliminar la pregunta: " + e.getMessage());
            return;
        }
        mostrarAviso(Alert.AlertType.INFORMATION, "Aviso",
                "Los datos de la pregunta " + seleccionada.getNombre() + " han sido eliminados del sistema."); // MSG023_01
        refrescarGrilla();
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

    private void refrescarGrilla() {
        if (hayBusqueda) {
            ejecutarBusqueda();
        }
    }

    private void ejecutarBusqueda() {
        List<PreguntaDTO> preguntas = gestorDePreguntas.buscarPreguntas(ultimaCompetencia, ultimoFactor, ultimoNombre);
        tblPreguntas.getItems().setAll(preguntas);
    }

    private Integer codigoFiltro(CompetenciaDTO competencia) {
        return competencia == null || competencia.getCodigo() == 0 ? null : competencia.getCodigo();
    }

    private Integer codigoFiltro(FactorDTO factor) {
        return factor == null || factor.getCodigo() == 0 ? null : factor.getCodigo();
    }

    private int idUsuarioLogueado() {
        return sesionActual.getUsuarioLogueado().getIdUsuario();
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
