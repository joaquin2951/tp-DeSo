package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.EvaluacionDTO;
import com.prueba.pruebatp.DTO.OrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.PuestoOrdenMeritoDTO;
import com.prueba.pruebatp.services.GestorDeOrdenDeMerito;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Seleccionar Evaluaciones */
@Component
@Scope("prototype")
public class PantallaSeleccionEvaluacionesController {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label lblPuestoSeleccionado;
    @FXML private CheckBox chkTodos;
    @FXML private VBox containerEvaluaciones;
    @FXML private Button btnAceptar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDeOrdenDeMerito gestorDeOrdenDeMerito;
    @Autowired
    private NavegadorPantallas navegador;

    private PuestoOrdenMeritoDTO puesto;
    // un casillero por evaluación, en el orden en que se muestran
    private final Map<CheckBox, EvaluacionDTO> casilleros = new LinkedHashMap<>();
    private boolean sincronizando = false;

    public void inicializar(PuestoOrdenMeritoDTO puesto, List<EvaluacionDTO> evaluaciones) {
        this.puesto = puesto;
        lblPuestoSeleccionado.setText(puesto.getNombre());

        containerEvaluaciones.getChildren().clear();
        casilleros.clear();
        for (EvaluacionDTO e : evaluaciones) {
            CheckBox casillero = new CheckBox("Evaluación " + e.getNroEvaluacion() + " - "
                    + e.getFechaCreacion().format(FECHA) + " (" + e.getCantidadCuestionarios()
                    + (e.getCantidadCuestionarios() == 1 ? " cuestionario)" : " cuestionarios)"));
            casillero.getStyleClass().add("custom-checkbox");
            casillero.selectedProperty().addListener((obs, antes, ahora) -> actualizarTodos());
            casilleros.put(casillero, e);
            containerEvaluaciones.getChildren().add(casillero);
        }
    }

    @FXML
    public void escucharClickTodas() {
        sincronizando = true;
        casilleros.keySet().forEach(c -> c.setSelected(chkTodos.isSelected()));
        sincronizando = false;
    }

    // TODAS queda tildado solo cuando todas las evaluaciones están tildadas
    private void actualizarTodos() {
        if (sincronizando) {
            return;
        }
        sincronizando = true;
        chkTodos.setSelected(casilleros.keySet().stream().allMatch(CheckBox::isSelected));
        sincronizando = false;
    }

    @FXML
    public void escucharClickAceptar() {
        List<EvaluacionDTO> elegidas = new ArrayList<>();
        casilleros.forEach((casillero, evaluacion) -> {
            if (casillero.isSelected()) {
                elegidas.add(evaluacion);
            }
        });
        if (elegidas.isEmpty()) {
            Alert alerta = new Alert(Alert.AlertType.WARNING);
            alerta.setTitle("Seleccionar Evaluaciones");
            alerta.setHeaderText(null);
            alerta.setContentText("Debe seleccionar al menos una evaluación.");
            alerta.initOwner(btnAceptar.getScene().getWindow());
            alerta.showAndWait();
            return;
        }

        Stage dialogo = (Stage) btnAceptar.getScene().getWindow();
        try {
            OrdenDeMeritoDTO orden = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), elegidas);

            // la pantalla del reporte reemplaza a la de búsqueda en la ventana principal
            Node origen = dialogo.getOwner().getScene().getRoot();
            dialogo.close();
            navegador.<PantallaEmitirOrdenDeMeritoController>abrirEnMismaVentana(
                    "/fxml/PantallaEmitirOrdenDeMerito.fxml", "Capital Humano - Orden de Mérito", origen,
                    c -> c.inicializar(orden));
        } catch (Exception e) {
            e.printStackTrace();
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("Error");
            alerta.setHeaderText(null);
            alerta.setContentText("No se pudo generar el orden de mérito.");
            alerta.showAndWait();
        }
    }

    @FXML
    public void escucharClickCancelar() {
        ((Stage) btnCancelar.getScene().getWindow()).close();
    }
}
