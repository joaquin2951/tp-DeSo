package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CandidatoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeEvaluaciones;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxTableCell;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/** Evaluar Candidatos: búsqueda y selección de candidatos. */
@Component
@Scope("prototype")
public class PantallaBusquedaCandidatoController implements Initializable {

    //les ponemos el mensaje que pusimos para la entrega 1 del TP.
    //Comentario Joaquín
    static final String MSG025_01 = "No ha seleccionado ningún candidato. Para continuar, seleccione al menos un candidato.";
    static final String MSG025_02 = "Existen uno o más candidatos seleccionados que tienen un cuestionario activo o en proceso. "
            + "Para continuar, quítelos de la grilla candidatos a evaluar.";

    /** Fila de las grillas: un candidato y su casilla "Seleccionado". */
    public static class FilaCandidato {
        private final CandidatoDTO candidato;
        private final BooleanProperty seleccionado = new SimpleBooleanProperty(false);

        FilaCandidato(CandidatoDTO candidato) { this.candidato = candidato; }

        public CandidatoDTO getCandidato() { return candidato; }
        public BooleanProperty seleccionadoProperty() { return seleccionado; }
    }

    @FXML private Label lblAvatar;
    @FXML private TextField txtNombre;
    @FXML private TextField txtApellido;
    @FXML private TextField txtNroCandidato;
    @FXML private Button btnBuscar;
    @FXML private Button btnAgregar;
    @FXML private Button btnQuitar;
    @FXML private Button btnVolver;
    @FXML private Button btnSiguiente;
    @FXML private TableView<FilaCandidato> tblResultados;
    @FXML private TableColumn<FilaCandidato, String> colResNombre;
    @FXML private TableColumn<FilaCandidato, String> colResApellido;
    @FXML private TableColumn<FilaCandidato, String> colResNroCandidato;
    @FXML private TableColumn<FilaCandidato, Boolean> colResSeleccionado;
    @FXML private TableView<FilaCandidato> tblAEvaluar;
    @FXML private TableColumn<FilaCandidato, String> colEvNombre;
    @FXML private TableColumn<FilaCandidato, String> colEvApellido;
    @FXML private TableColumn<FilaCandidato, String> colEvNroCandidato;
    @FXML private TableColumn<FilaCandidato, Boolean> colEvSeleccionado;

    @Autowired
    private GestorDeEvaluaciones gestorDeEvaluaciones;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        colResNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCandidato().getNombre()));
        colResApellido.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCandidato().getApellido()));
        colResNroCandidato.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getCandidato().getLegajo())));
        colResSeleccionado.setCellValueFactory(c -> c.getValue().seleccionadoProperty());
        colResSeleccionado.setCellFactory(CheckBoxTableCell.forTableColumn(colResSeleccionado));

        colEvNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCandidato().getNombre()));
        colEvApellido.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCandidato().getApellido()));
        colEvNroCandidato.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getCandidato().getLegajo())));
        colEvSeleccionado.setCellValueFactory(c -> c.getValue().seleccionadoProperty());
        colEvSeleccionado.setCellFactory(CheckBoxTableCell.forTableColumn(colEvSeleccionado));

        tblResultados.setPlaceholder(new Label("Use Buscar para listar candidatos"));
        tblAEvaluar.setPlaceholder(new Label("Todavía no agregó candidatos"));
    }

    /** Punto de entrada desde la pantalla principal  */
    public void inicializar() {

    }

    @FXML
    public void escucharClickBuscar() {
        List<CandidatoDTO> encontrados = gestorDeEvaluaciones.buscarCandidatosParaEvaluar(
                txtNombre.getText().trim(), txtApellido.getText().trim(), txtNroCandidato.getText().trim());
        tblResultados.getItems().clear();
        encontrados.forEach(c -> tblResultados.getItems().add(new FilaCandidato(c)));
    }

    @FXML
    public void escucharClickAgregar() {
        List<FilaCandidato> marcados = tblResultados.getItems().stream()
                .filter(f -> f.seleccionadoProperty().get()).toList();
        if (marcados.isEmpty()) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", MSG025_01);
            return;
        }
        for (FilaCandidato fila : marcados) {
            boolean yaEsta = tblAEvaluar.getItems().stream()
                    .anyMatch(f -> f.getCandidato().getLegajo() == fila.getCandidato().getLegajo());
            if (!yaEsta) {
                tblAEvaluar.getItems().add(new FilaCandidato(fila.getCandidato()));
            }
            fila.seleccionadoProperty().set(false);
        }
    }

    @FXML
    public void escucharClickQuitar() {
        List<FilaCandidato> marcados = tblAEvaluar.getItems().stream()
                .filter(f -> f.seleccionadoProperty().get()).toList();
        if (marcados.isEmpty()) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", MSG025_01);
            return;
        }
        tblAEvaluar.getItems().removeAll(marcados);
    }

    @FXML
    public void escucharClickSiguiente() {
        List<CandidatoDTO> candidatos = tblAEvaluar.getItems().stream().map(FilaCandidato::getCandidato).toList();
        if (candidatos.isEmpty()) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", MSG025_01);
            return;
        }
        List<CandidatoDTO> conCuestionarioActivo = gestorDeEvaluaciones.verificarCuestionariosActivos(candidatos);
        if (!conCuestionarioActivo.isEmpty()) {
            String detalle = String.join("\n", conCuestionarioActivo.stream()
                    .map(c -> "  • " + c.getApellido() + ", " + c.getNombre() + " (Nº " + c.getLegajo() + ")")
                    .toList());
            mostrarAviso(Alert.AlertType.ERROR, "Error", MSG025_02 + "\n\n" + detalle);
            return;
        }
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaEvaluacionCandidato.fxml",
                    "Capital Humano - Función a Evaluar", btnSiguiente,
                    (PantallaEvaluacionCandidatoController pantalla) -> pantalla.inicializar(candidatos));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir la pantalla siguiente");
        }
    }

    @FXML
    public void escucharClickVolver() {
        volverAPantallaPrincipal(btnVolver);
    }

    static void volverAPantallaPrincipal(NavegadorPantallas navegador, javafx.scene.Node origen) {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaPrincipal.fxml", "Capital Humano - Panel Principal", origen);
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("No se pudo volver a la pantalla principal");
            alert.showAndWait();
        }
    }

    private void volverAPantallaPrincipal(javafx.scene.Node origen) {
        volverAPantallaPrincipal(navegador, origen);
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
