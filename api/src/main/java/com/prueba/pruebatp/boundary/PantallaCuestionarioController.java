package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.BloqueCuestionarioDTO;
import com.prueba.pruebatp.DTO.OpcionCuestionarioDTO;
import com.prueba.pruebatp.DTO.PreguntaCuestionarioDTO;
import com.prueba.pruebatp.DTO.RespuestaCandidatoDTO;
import com.prueba.pruebatp.DTO.ResultadoGuardadoBloqueDTO;
import com.prueba.pruebatp.services.GestorDeCuestionario;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

/** Completar Cuestionario, bloque en curso. */
@Component
@Scope("prototype")
public class PantallaCuestionarioController implements Initializable {

    static final String MSG26_01 = "Complete todas las preguntas antes de continuar con el cuestionario";

    @FXML private Label lblTiempoRestante;
    @FXML private Label lblTituloBloque;
    @FXML private ProgressBar progressBarBloques;
    @FXML private VBox contenedorPreguntas;
    @FXML private Button btnSiguiente;

    @Autowired
    private GestorDeCuestionario gestorDeCuestionario;
    @Autowired
    private NavegadorPantallas navegador;
    @Autowired
    private com.prueba.pruebatp.DTO.sesion.SesionActual sesionActual;

    private BloqueCuestionarioDTO bloqueActual;
    // un grupo de botones radiales por pregunta (clave: idBloquePregunta)
    private final Map<Integer, ToggleGroup> gruposPorPregunta = new LinkedHashMap<>();

    private Timeline reloj;
    private long segundosRestantes;
    private boolean cerrando = false;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        reloj = new Timeline(new KeyFrame(Duration.seconds(1), e -> tick()));
        reloj.setCycleCount(Animation.INDEFINITE);
    }

    /** Muestra un bloque; se vuelve a llamar con cada bloque siguiente. */
    public void inicializar(BloqueCuestionarioDTO datosBloque) {
        this.bloqueActual = datosBloque;
        this.segundosRestantes = datosBloque.getSegundosRestantes();
        actualizarReloj();
        if (reloj.getStatus() != Animation.Status.RUNNING) {
            reloj.play();
        }

        lblTituloBloque.setText("Bloque " + datosBloque.getNumeroBloque() + " de " + datosBloque.getTotalBloques());
        progressBarBloques.setProgress((datosBloque.getNumeroBloque() - 1) / (double) datosBloque.getTotalBloques());
        btnSiguiente.setText(datosBloque.isEsUltimoBloque() ? "Finalizar ✔" : "Siguiente Bloque ➔");

        contenedorPreguntas.getChildren().clear();
        gruposPorPregunta.clear();
        for (PreguntaCuestionarioDTO pregunta : datosBloque.getPreguntas()) {
            contenedorPreguntas.getChildren().add(crearTarjeta(pregunta));
        }
    }

    private VBox crearTarjeta(PreguntaCuestionarioDTO pregunta) {
        VBox tarjeta = new VBox(10);
        tarjeta.getStyleClass().add("question-card");

        Label texto = new Label(pregunta.getOrden() + ". " + pregunta.getTexto());
        texto.getStyleClass().add("question-text");
        texto.setWrapText(true);
        tarjeta.getChildren().add(texto);

        if (pregunta.getDescripcion() != null && !pregunta.getDescripcion().isBlank()) {
            Label descripcion = new Label(pregunta.getDescripcion());
            descripcion.getStyleClass().add("question-description");
            descripcion.setWrapText(true);
            tarjeta.getChildren().add(descripcion);
        }

        ToggleGroup grupo = new ToggleGroup();
        for (OpcionCuestionarioDTO opcion : pregunta.getOpciones()) {
            RadioButton radio = new RadioButton(opcion.getDescripcion());
            radio.getStyleClass().add("option-radio");
            radio.setToggleGroup(grupo);
            radio.setUserData(opcion.getIdOpcion());
            tarjeta.getChildren().add(radio);
        }
        gruposPorPregunta.put(pregunta.getIdBloquePregunta(), grupo);
        return tarjeta;
    }

    //reloj

    private void tick() {
        segundosRestantes--;
        actualizarReloj();
        if (segundosRestantes <= 0) {
            forzarCierrePorTiempoExpirado();
        }
    }

    private void actualizarReloj() {
        long s = Math.max(0, segundosRestantes);
        lblTiempoRestante.setText(String.format("Tiempo Restante: %02d:%02d", s / 60, s % 60));
    }

    //se agotó el tiempo máximo; queda INCOMPLETO si faltaban bloques
    private void forzarCierrePorTiempoExpirado() {
        if (cerrando) {
            return;
        }
        cerrando = true;
        reloj.stop();
        try {
            gestorDeCuestionario.finalizarCuestionario(bloqueActual.getIdCuestionario());
        } catch (Exception e) {
            e.printStackTrace();
        }
        mostrarPopUpFinalizacionCuestionario();
    }


    @FXML
    public void escucharClickSiguiente() {
        if (cerrando) {
            return;
        }
        List<RespuestaCandidatoDTO> respuestas = capturarRespuestasUsuario();

        ResultadoGuardadoBloqueDTO resultado;
        try {
            resultado = gestorDeCuestionario.guardarRespuestasBloque(
                    bloqueActual.getIdCuestionario(), bloqueActual.getNumeroBloque(), respuestas);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudieron guardar las respuestas: " + e.getMessage());
            return;
        }

        if (resultado.isPreguntasSinResponder()) {
            mostrarAviso(Alert.AlertType.WARNING, "Aviso", MSG26_01);
        } else if (resultado.getSiguienteBloque() != null) {
            mostrarAviso(Alert.AlertType.INFORMATION, "Bloque completo",
                    "Ha respondido todas las preguntas del bloque " + bloqueActual.getNumeroBloque()
                            + " de " + bloqueActual.getTotalBloques());
            inicializar(resultado.getSiguienteBloque());
        } else {
            cerrando = true;
            reloj.stop();
            try {
                gestorDeCuestionario.finalizarCuestionario(bloqueActual.getIdCuestionario());
            } catch (Exception e) {
                e.printStackTrace();
                mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo finalizar el cuestionario: " + e.getMessage());
                return;
            }
            mostrarPopUpFinalizacionCuestionario();
        }
    }

    private List<RespuestaCandidatoDTO> capturarRespuestasUsuario() {
        List<RespuestaCandidatoDTO> respuestas = new ArrayList<>();
        gruposPorPregunta.forEach((idBloquePregunta, grupo) -> {
            Toggle elegido = grupo.getSelectedToggle();
            if (elegido != null) {
                respuestas.add(new RespuestaCandidatoDTO(idBloquePregunta, (Integer) elegido.getUserData()));
            }
        });
        return respuestas;
    }

    private void mostrarPopUpFinalizacionCuestionario() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaCuestionarioFinalizado.fxml",
                    "Capital Humano - Cuestionario Finalizado", btnSiguiente);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.INFORMATION, "Cuestionario Finalizado", "¡Gracias por su tiempo!");
            PantallaCuestionarioInstruccionesController.volverAlIngreso(navegador, sesionActual, btnSiguiente);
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
