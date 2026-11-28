package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeEvaluaciones;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.DirectoryChooser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.io.File;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/** Evaluar Candidatos - claves generadas, confirmación y exportación a Excel. */
@Component
@Scope("prototype")
public class PantallaCandidatosAEvaluarController implements Initializable {

    @FXML private Label lblAvatar;
    @FXML private Label lblPuesto;
    @FXML private Label lblEmpresa;
    @FXML private TableView<ClavesCandidatoDTO> tblCandidatosClaves;
    @FXML private TableColumn<ClavesCandidatoDTO, String> colApellido;
    @FXML private TableColumn<ClavesCandidatoDTO, String> colNombre;
    @FXML private TableColumn<ClavesCandidatoDTO, String> colTipoDoc;
    @FXML private TableColumn<ClavesCandidatoDTO, String> colNroDoc;
    @FXML private TableColumn<ClavesCandidatoDTO, String> colClave;
    @FXML private Button btnFinalizar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDeEvaluaciones gestorDeEvaluaciones;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    private PuestoDTO puesto;
    private List<ClavesCandidatoDTO> claves = List.of();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        colApellido.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getApellido()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colTipoDoc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipoDocumento()));
        colNroDoc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNroDocumento()));
        colClave.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getClaveAcceso()));
    }

    public void inicializar(PuestoDTO puesto, List<ClavesCandidatoDTO> claves) {
        this.puesto = puesto;
        this.claves = claves;
        lblPuesto.setText(puesto.getNombre());
        lblEmpresa.setText(puesto.getNombreEmpresa());
        tblCandidatosClaves.getItems().setAll(claves);
    }

    @FXML
    public void escucharClickCancelar() {
        PantallaBusquedaCandidatoController.volverAPantallaPrincipal(navegador, btnCancelar);
    }

    @FXML
    public void escucharClickFinalizar() {
        try {
            gestorDeEvaluaciones.generarEvaluacion(claves, puesto.getCodigo(),
                    sesionActual.getUsuarioLogueado().getIdUsuario());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar la evaluación: " + e.getMessage());
            return;
        }

        if (mostrarPopUpExportar()) {
            exportar();
        }
        PantallaBusquedaCandidatoController.volverAPantallaPrincipal(navegador, btnFinalizar);
    }

    // devuelve true si el consultor quiere exportar
    private boolean mostrarPopUpExportar() {
        ButtonType si = new ButtonType("SI", javafx.scene.control.ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("NO", javafx.scene.control.ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Datos guardados correctamente. ¿Desea exportar la lista de candidatos con sus claves a un archivo Excel?",
                si, no);
        alert.setTitle("Datos guardados");
        alert.setHeaderText(null);
        return alert.showAndWait().filter(b -> b == si).isPresent();
    }

    private void exportar() {
        // Si cancela la selección de carpeta se vuelve a preguntar
        while (true) {
            File carpeta = seleccionarCarpetaDestino();
            if (carpeta != null) {
                String nombreArchivo = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"))
                        + "-" + nombreSeguro(puesto.getNombre()) + ".xls";
                String ruta = new File(carpeta, nombreArchivo).getAbsolutePath();
                try {
                    gestorDeEvaluaciones.exportarListaCandidatosConClaves(claves, ruta);
                } catch (Exception e) {
                    e.printStackTrace();
                    mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar el archivo: " + e.getMessage());
                    return;
                }
                Alert alert = new Alert(Alert.AlertType.INFORMATION,
                        "Su archivo " + nombreArchivo + " se ha guardado correctamente en la ruta: "
                                + carpeta.getAbsolutePath(), new ButtonType("Entendido"));
                alert.setTitle("Guardado Exitoso");
                alert.setHeaderText(null);
                alert.showAndWait();
                return;
            }
            Alert reintento = new Alert(Alert.AlertType.CONFIRMATION,
                    "No seleccionó ninguna carpeta. ¿Desea elegir una carpeta para guardar el archivo?",
                    ButtonType.YES, ButtonType.NO);
            reintento.setTitle("Exportar");
            reintento.setHeaderText(null);
            Optional<ButtonType> respuesta = reintento.showAndWait();
            if (respuesta.isEmpty() || respuesta.get() != ButtonType.YES) {
                return;
            }
        }
    }

    private File seleccionarCarpetaDestino() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Seleccione la carpeta donde guardar el archivo");
        return chooser.showDialog(btnFinalizar.getScene().getWindow());
    }

    // el nombre del puesto va en el nombre del archivo y scamos los caracteres no validos
    private String nombreSeguro(String nombre) {
        return nombre.replaceAll("[\\\\/:*?\"<>|]", "").trim().replaceAll("\\s+", "");
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
