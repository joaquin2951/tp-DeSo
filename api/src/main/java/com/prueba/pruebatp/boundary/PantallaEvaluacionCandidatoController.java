package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CandidatoDTO;
import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeEvaluaciones;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/** Evaluar Candidatos - selección del puesto a evaluar. */
@Component
@Scope("prototype")
public class PantallaEvaluacionCandidatoController implements Initializable {

    static final String MSG025_04 = "No ha seleccionado ninguna función para evaluar. Para continuar, seleccione una.";

    @FXML private Label lblAvatar;
    @FXML private ComboBox<PuestoDTO> drpFuncion;
    @FXML private Label lblSubtituloCompetencias;
    @FXML private TableView<PuestoCompetenciaDTO> tblCompetencias;
    @FXML private TableColumn<PuestoCompetenciaDTO, String> colCompNombre;
    @FXML private TableColumn<PuestoCompetenciaDTO, String> colCompPuntajeMinimo;
    @FXML private Button btnCancelar;
    @FXML private Button btnSiguiente;

    @Autowired
    private GestorDeEvaluaciones gestorDeEvaluaciones;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    private List<CandidatoDTO> candidatos = List.of();
    private PuestoDTO puestoSeleccionado;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        drpFuncion.setConverter(new StringConverter<PuestoDTO>() {
            @Override public String toString(PuestoDTO p) {
                return p == null ? "" : p.getNombre() + " - " + p.getNombreEmpresa();
            }
            @Override public PuestoDTO fromString(String s) { return null; }
        });
        drpFuncion.getItems().setAll(gestorDeEvaluaciones.obtenerPuestos());

        colCompNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompetencia()));
        colCompPuntajeMinimo.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getPuntajeMinimo())));
        tblCompetencias.setPlaceholder(new Label("Seleccione una función para ver sus competencias"));
    }

    /** @param candidatos los candidatos elegidos en la pantalla anterior */
    public void inicializar(List<CandidatoDTO> candidatos) {
        this.candidatos = candidatos;
    }

    @FXML
    public void escucharCambioFuncion() {
        PuestoDTO elegido = drpFuncion.getValue();
        if (elegido == null) {
            return;
        }
        puestoSeleccionado = gestorDeEvaluaciones.seleccionarPuesto(elegido.getCodigo());
        lblSubtituloCompetencias.setText("COMPETENCIAS DEL PUESTO " + puestoSeleccionado.getNombre().toUpperCase()
                + " PERTENECIENTE A LA EMPRESA " + puestoSeleccionado.getNombreEmpresa().toUpperCase());
        tblCompetencias.getItems().setAll(puestoSeleccionado.getCompetencias());
    }

    @FXML
    public void escucharClickSiguiente() {
        if (puestoSeleccionado == null) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", MSG025_04);
            return;
        }

        List<CompetenciaDTO> noEvaluables = gestorDeEvaluaciones.verificarCompetenciasEvaluables(puestoSeleccionado.getCodigo());
        if (!noEvaluables.isEmpty()) {
            //el caso de uso termina
            String lista = String.join(", ", noEvaluables.stream().map(CompetenciaDTO::getNombre).toList());
            Alert alert = new Alert(Alert.AlertType.ERROR, "Las siguientes competencias no pueden ser evaluadas: "
                    + lista + ".", new ButtonType("Entendido"));
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.showAndWait();
            PantallaBusquedaCandidatoController.volverAPantallaPrincipal(navegador, btnSiguiente);
            return;
        }

        List<ClavesCandidatoDTO> claves = gestorDeEvaluaciones.generarClaves(candidatos);
        PuestoDTO puesto = puestoSeleccionado;
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaCandidatosAEvaluar.fxml",
                    "Capital Humano - Candidatos a Evaluar", btnSiguiente,
                    (PantallaCandidatosAEvaluarController pantalla) -> pantalla.inicializar(puesto, claves));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo abrir la pantalla siguiente");
        }
    }

    @FXML
    public void escucharClickCancelar() {
        PantallaBusquedaCandidatoController.volverAPantallaPrincipal(navegador, btnCancelar);
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
