package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.ResultadoImportacionDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeCandidatos;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;

/** Importar candidatos. */
@Component
@Scope("prototype")
public class PantallaImportarCandidatosController implements Initializable {

    @FXML private Label lblAvatar;
    @FXML private TextField txtRutaArchivo;
    @FXML private Button btnExaminar;
    @FXML private Button btnImportar;
    @FXML private Button btnCancelar;
    @FXML private VBox boxProgreso;
    @FXML private ProgressBar barraProgreso;
    @FXML private Label lblProgreso;

    @Autowired
    private GestorDeCandidatos gestorDeCandidatos;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    private File carpetaInicial = new File(System.getProperty("user.home"));

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());
        // la ruta del archivo no se pasa a mayúsculas: se muestra tal como la eligió el actor
        ReglasDeEntrada.limitarLongitud(txtRutaArchivo, 0);
        btnImportar.disableProperty().bind(txtRutaArchivo.textProperty().isEmpty());
        mostrarProgreso(false);
    }

    // el actor elige en qué carpeta está el archivo CSV
    @FXML
    public void escucharClickExaminar() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Seleccionar el archivo CSV de candidatos");
        selector.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Archivos CSV (*.csv)", "*.csv"),
                new FileChooser.ExtensionFilter("Todos los archivos", "*.*"));
        if (carpetaInicial.isDirectory()) {
            selector.setInitialDirectory(carpetaInicial);
        }
        File archivo = selector.showOpenDialog(btnExaminar.getScene().getWindow());
        if (archivo != null) {
            txtRutaArchivo.setText(archivo.getAbsolutePath());
            carpetaInicial = archivo.getParentFile();
        }
    }

    // la importación corre en segundo plano mientras se muestra la barra de avance
    @FXML
    public void escucharClickImportar() {
        String ruta = txtRutaArchivo.getText();
        int idUsuario = sesionActual.getUsuarioLogueado().getIdUsuario();

        Task<ResultadoImportacionDTO> importacion = new Task<>() {
            @Override
            protected ResultadoImportacionDTO call() {
                return gestorDeCandidatos.importarCandidatos(ruta, idUsuario, avance -> updateProgress(avance, 1));
            }
        };
        barraProgreso.progressProperty().bind(importacion.progressProperty());
        importacion.setOnSucceeded(e -> {
            terminarProgreso();
            mostrarResultado(importacion.getValue());
        });
        importacion.setOnFailed(e -> {
            terminarProgreso();
            Throwable error = importacion.getException();
            if (error != null && !(error instanceof IllegalArgumentException)) {
                error.printStackTrace();
            }
            mostrarAviso(Alert.AlertType.ERROR, "Importar candidatos", "No se pudo realizar la importación. "
                    + (error == null || error.getMessage() == null ? "" : error.getMessage()));
        });

        mostrarProgreso(true);
        Thread hilo = new Thread(importacion, "importacion-candidatos");
        hilo.setDaemon(true);
        hilo.start();
    }

    // estadística, Aceptar y vuelta a la pantalla principal
    private void mostrarResultado(ResultadoImportacionDTO r) {
        StringBuilder texto = new StringBuilder("La importación de candidatos se realizó con éxito.\n\n")
                .append("Candidatos creados: ").append(r.getCreados()).append('\n')
                .append("Candidatos actualizados: ").append(r.getActualizados()).append('\n')
                .append("Candidatos eliminados: ").append(r.getEliminados());
        if (r.getSinCambios() > 0) {
            texto.append("\nFilas sin cambios: ").append(r.getSinCambios());
        }

        Alert alerta = new Alert(r.getErrores().isEmpty() ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING,
                "", new ButtonType("Aceptar"));
        alerta.setTitle("Importar candidatos");
        alerta.setHeaderText(null);
        if (!r.getErrores().isEmpty()) {
            texto.append("\n\nFilas no importadas por errores: ").append(r.getErrores().size())
                    .append(" (ver detalle)");
            TextArea detalle = new TextArea(String.join("\n", r.getErrores()));
            detalle.setEditable(false);
            detalle.setWrapText(true);
            detalle.setPrefRowCount(10);
            alerta.getDialogPane().setExpandableContent(detalle);
        }
        alerta.setContentText(texto.toString());
        alerta.showAndWait();
        volverAPantallaPrincipal();
    }

    @FXML
    public void escucharClickCancelar() {
        volverAPantallaPrincipal();
    }

    private void volverAPantallaPrincipal() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaPrincipal.fxml", "Capital Humano - Panel Principal", btnCancelar);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo volver a la pantalla principal");
        }
    }

    private void mostrarProgreso(boolean importando) {
        boxProgreso.setVisible(importando);
        boxProgreso.setManaged(importando);
        btnExaminar.setDisable(importando);
        btnCancelar.setDisable(importando);
        btnImportar.setVisible(!importando);
        btnImportar.setManaged(!importando);
        lblProgreso.setText(importando ? "Importando candidatos, aguarde por favor..." : "");
    }

    private void terminarProgreso() {
        barraProgreso.progressProperty().unbind();
        mostrarProgreso(false);
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
