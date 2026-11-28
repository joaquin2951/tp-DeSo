package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.UsuarioDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.ResourceBundle;

@Component // para que Spring pueda inyectarle dependencias
public class PantallaPrincipalController implements Initializable {

    @FXML private Label lblBienvenida;
    @FXML private Label lblAvatar;

    @FXML private Button btnSalir;
    @FXML private Button btnPuestos;
    @FXML private Button btnCompetencias;
    @FXML private Button btnFactores;
    @FXML private Button btnPreguntas;
    @FXML private Button btnOpcionesDeRespuestas;
    // En la pantalla estas tres opciones son tarjetas (HBox) clickeables
    @FXML private HBox btnEvaluarCandidatos;
    @FXML private HBox btnReporteComparativo;
    @FXML private HBox btnOrdenDeMeritos;
    @FXML private HBox btnImportarCandidatos;

    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        UsuarioDTO usuario = sesionActual.getUsuarioLogueado();
        if (usuario != null) {
            lblBienvenida.setText("Bienvenido, " + usuario.getNombre() + " " + usuario.getApellido());
            lblAvatar.setText(iniciales(usuario));
        }
    }

    private String iniciales(UsuarioDTO u) {
        String n = u.getNombre() == null || u.getNombre().isEmpty() ? "" : u.getNombre().substring(0, 1);
        String a = u.getApellido() == null || u.getApellido().isEmpty() ? "" : u.getApellido().substring(0, 1);
        return (n + a).toUpperCase();
    }

    @FXML
    public void escucharClickSalir() {
        sesionActual.cerrarSesion();
        try {
            navegador.abrirEnNuevaVentana("/fxml/PantallaAutenticacionUsuario.fxml",
                    "Sistema de Evaluación de Candidatos", lblBienvenida);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo volver a la pantalla de ingreso");
        }
    }

    @FXML
    public void escucharClickPuestos() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaBusquedaPuesto.fxml",
                    "Capital Humano - Gestor de Puestos", lblBienvenida);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de puestos");
        }
    }

    @FXML
    public void escucharClickCompetencias() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaBusquedaCompetencia.fxml",
                    "Capital Humano - Gestor de Competencias", lblBienvenida);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de competencias");
        }
    }

    @FXML
    public void escucharClickFactores() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaBusquedaFactor.fxml",
                    "Capital Humano - Gestor de Factores", lblBienvenida);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de factores");
        }
    }

    @FXML
    public void escucharClickPreguntas() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaBusquedaPregunta.fxml",
                    "Capital Humano - Gestor de Preguntas", lblBienvenida);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de preguntas");
        }
    }

    @FXML
    public void escucharClickOpcionesDeRespuestas() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaBusquedaRespuesta.fxml",
                    "Capital Humano - Gestor de Opciones de Respuesta", lblBienvenida);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de opciones de respuesta");
        }
    }

    @FXML
    public void escucharClickEvaluarCandidatos() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaBusquedaCandidato.fxml",
                    "Capital Humano - Evaluar Candidatos", lblBienvenida,
                    (PantallaBusquedaCandidatoController pantalla) -> pantalla.inicializar());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de evaluación de candidatos");
        }
    }

    @FXML
    public void escucharClickReporteComparativo() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaBusquedaFunciones.fxml", "Capital Humano - Reporte Comparativo", btnReporteComparativo);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla del reporte comparativo");
        }
    }

    @FXML
    public void escucharClickOrdenDeMeritos() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaOrdenDeMerito.fxml", "Capital Humano - Orden de Mérito", btnOrdenDeMeritos);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de orden de mérito");
        }
    }

    @FXML
    public void escucharClickImportarCandidatos() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaImportarCandidatos.fxml", "Capital Humano - Importar Candidatos", btnImportarCandidatos);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la pantalla de importación de candidatos");
        }
    }

    private void mostrarEnConstruccion(String funcionalidad) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("En construcción");
        alert.setHeaderText(funcionalidad);
        alert.setContentText("Esta funcionalidad todavía no está implementada.");
        alert.showAndWait();
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("Error al abrir la pantalla");
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
