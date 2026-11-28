package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.BloqueCuestionarioDTO;
import com.prueba.pruebatp.DTO.CuestionarioDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeCuestionario;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

/* Completar Cuestionario, instrucciones. Habla únicamente con GestorDeCuestionario. */
@Component
@Scope("prototype")
public class PantallaCuestionarioInstruccionesController implements Initializable {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

    @FXML private Label lblAvatar;
    @FXML private Label lblMensajeInstruccion;
    @FXML private Label lblTextoInstrucciones;
    @FXML private Button btnAceptar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDeCuestionario gestorDeCuestionario;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    private CuestionarioDTO cuestionario;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesCandidato());
        btnAceptar.setDisable(true);
    }

    /**
     * Lo invoca la autenticación con el legajo del candidato
     * La verificación se hace cuando la
     * pantalla ya está en la ventana, porque si el cuestionario venció se muestra un mensaje y se vuelve al ingreso.
     */
    public void inicializar(int legajo) {
        Platform.runLater(() -> cargar(legajo));
    }

    private void cargar(int legajo) {
        try {
            cuestionario = gestorDeCuestionario.obtenerCuestionarioActivo(legajo);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", e.getMessage());
            volverAlIngreso(navegador, sesionActual, btnCancelar);
            return;
        }

        switch (cuestionario.getEstado()) {
            case INCOMPLETO -> {
                mostrarAviso(Alert.AlertType.WARNING, "Cuestionario vencido",
                        "Se excedió el límite de tiempo de su último intento del cuestionario. Fecha de realización: "
                                + cuestionario.getFechaReferencia().format(FORMATO_FECHA));
                volverAlIngreso(navegador, sesionActual, btnCancelar);
            }
            case SIN_CONTESTAR -> {
                mostrarAviso(Alert.AlertType.WARNING, "Cuestionario vencido",
                        "Ha excedido el límite de tiempo para empezar el cuestionario. Fecha límite: "
                                + cuestionario.getFechaReferencia().format(FORMATO_FECHA));
                volverAlIngreso(navegador, sesionActual, btnCancelar);
            }
            default -> presentarInstrucciones();
        }
    }

    private void presentarInstrucciones() {
        lblMensajeInstruccion.setText("Responda las preguntas a continuación en un lapso de "
                + cuestionario.getTiempoMaximoMinutos() + " minutos");
        String texto = cuestionario.getTextoInstrucciones() == null ? "" : cuestionario.getTextoInstrucciones();
        if (cuestionario.getSegundosRestantes() < cuestionario.getTiempoMaximoMinutos() * 60L) {
            long minutos = Math.max(1, cuestionario.getSegundosRestantes() / 60);
            texto += (texto.isEmpty() ? "" : "\n\n") + "Ya había iniciado este cuestionario: le quedan aproximadamente "
                    + minutos + " minutos.";
        }
        lblTextoInstrucciones.setText(texto);
        lblTextoInstrucciones.setVisible(!texto.isEmpty());
        lblTextoInstrucciones.setManaged(!texto.isEmpty());
        btnAceptar.setDisable(false);
    }

    @FXML
    public void escucharClickCancelar() {
        volverAlIngreso(navegador, sesionActual, btnCancelar); // el CU termina
    }

    @FXML
    public void escucharClickAceptar() {
        try {
            BloqueCuestionarioDTO bloque = gestorDeCuestionario.iniciarCuestionario(cuestionario.getIdCuestionario());
            if (bloque == null) { // ya estaba todo respondido: el cuestionario se cerró
                navegador.abrirEnMismaVentana("/fxml/PantallaCuestionarioFinalizado.fxml",
                        "Capital Humano - Cuestionario Finalizado", btnAceptar);
                return;
            }
            navegador.abrirEnMismaVentana("/fxml/PantallaCuestionario.fxml",
                    "Capital Humano - Cuestionario", btnAceptar,
                    (PantallaCuestionarioController pantalla) -> pantalla.inicializar(bloque));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo iniciar el cuestionario: " + e.getMessage());
        }
    }

    /** Cierra la sesión del candidato y vuelve a la pantalla de ingreso. */
    static void volverAlIngreso(NavegadorPantallas navegador, SesionActual sesionActual, Node origen) {
        sesionActual.cerrarSesion();
        try {
            navegador.abrirEnNuevaVentana("/fxml/PantallaAutenticacionUsuario.fxml",
                    "Sistema de Evaluación de Candidatos", origen);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
