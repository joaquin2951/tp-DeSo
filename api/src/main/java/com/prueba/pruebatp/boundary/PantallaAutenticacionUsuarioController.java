package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CandidatoDTO;
import com.prueba.pruebatp.DTO.UsuarioDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.TipoDeLogueo;
import com.prueba.pruebatp.services.GestorDeAutenticacion;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.ResourceBundle;

@Component // para que Spring pueda inyectarle dependencias
public class PantallaAutenticacionUsuarioController implements Initializable {

    private static final String ESTILO_MODO_ACTIVO = "mode-btn-active";

    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private GestorDeAutenticacion gestorDeAutenticacion;
    @Autowired
    private NavegadorPantallas navegador;

    @FXML private VBox panelAcciones;

    @FXML private VBox panelConsultor;
    @FXML private TextField txtNombreUsuario;
    @FXML private PasswordField txtContrasenia;

    @FXML private VBox panelCandidato;
    @FXML private ComboBox<String> drpTipoDocumento;
    @FXML private TextField txtNroDocumento;
    @FXML private PasswordField txtClaveAcceso;

    @FXML private Button btnIngresarUsuarioConsultor;
    @FXML private Button btnRealizarCuestionario;
    @FXML private Button btnIngresar;
    @FXML private Button btnCancelar;

    private TipoDeLogueo modoDeLogueo;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        drpTipoDocumento.getItems().addAll("DNI", "LE", "LC", "PP");
        drpTipoDocumento.setValue("DNI");

        ReglasDeEntrada.mayusculasConLimite(txtNombreUsuario, 15);
        ReglasDeEntrada.limitarLongitud(txtContrasenia, 20);

        // Estado por defecto al abrir la ventana: Consultor seleccionado
        inicializarFormularioLogin(TipoDeLogueo.CONSULTOR);
    }

    public void inicializarFormularioLogin(TipoDeLogueo modo) {
        this.modoDeLogueo = modo;
        boolean esCandidato = modo == TipoDeLogueo.CANDIDATO;

        panelCandidato.setVisible(esCandidato);
        panelCandidato.setManaged(esCandidato);
        panelConsultor.setVisible(!esCandidato);
        panelConsultor.setManaged(!esCandidato);

        marcarModoActivo(esCandidato ? btnRealizarCuestionario : btnIngresarUsuarioConsultor,
                esCandidato ? btnIngresarUsuarioConsultor : btnRealizarCuestionario);
        limpiarCampos();
    }

    private void marcarModoActivo(Button activo, Button inactivo) {
        if (!activo.getStyleClass().contains(ESTILO_MODO_ACTIVO)) {
            activo.getStyleClass().add(ESTILO_MODO_ACTIVO);
        }
        inactivo.getStyleClass().remove(ESTILO_MODO_ACTIVO);
    }

    @FXML
    public void escucharClickIngresarUsuarioConsultor() {
        inicializarFormularioLogin(TipoDeLogueo.CONSULTOR);
    }

    @FXML
    public void escucharClickRealizarCuestionario() {
        inicializarFormularioLogin(TipoDeLogueo.CANDIDATO);
    }

    @FXML
    public void escucharClickCancelar() {
        limpiarCampos();
    }

    @FXML
    public void escucharClickIngresar() {
        if (modoDeLogueo == TipoDeLogueo.CANDIDATO) {
            ingresarComoCandidato();
        } else {
            ingresarComoConsultor();
        }
    }

    private void ingresarComoConsultor() {
        String nombreUsuario = txtNombreUsuario.getText().trim();
        String contrasenia = txtContrasenia.getText();

        if (nombreUsuario.isEmpty() || contrasenia.isEmpty()) {
            mostrarPopUpMensajeError("Se deben completar todos los campos");
            return;
        }

        try {
            UsuarioDTO usuario = gestorDeAutenticacion.autenticarConsultor(nombreUsuario, contrasenia);
            sesionActual.setUsuarioLogueado(usuario);
            navegador.abrirEnNuevaVentana("/fxml/PantallaPrincipal.fxml",
                    "Capital Humano - Panel Principal", btnIngresar);
        } catch (IllegalArgumentException e) {
            mostrarPopUpMensajeError(e.getMessage());
            limpiarCampos();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarPopUpMensajeError("No se pudo abrir la pantalla principal");
        }
    }

    private void ingresarComoCandidato() {
        String tipoDoc = drpTipoDocumento.getValue();
        String nroDoc = txtNroDocumento.getText().trim();
        String clave = txtClaveAcceso.getText();

        if (tipoDoc == null || nroDoc.isEmpty() || clave.isEmpty()) {
            mostrarPopUpMensajeError("Se deben completar todos los campos");
            return;
        }

        try {
            CandidatoDTO candidato = gestorDeAutenticacion.autenticarCandidato(tipoDoc, nroDoc, clave);
            sesionActual.setCandidatoLogueado(candidato);
            abrirPantallaCuestionario(candidato);
        } catch (IllegalArgumentException e) {
            mostrarPopUpMensajeError(e.getMessage());
            limpiarCampos();
        }
    }

    //El candidato autenticado pasa a la pantalla de instrucciones del cuestionario
    private void abrirPantallaCuestionario(CandidatoDTO candidato) {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaCuestionarioInstrucciones.fxml",
                    "Capital Humano - Cuestionario", btnIngresar,
                    (PantallaCuestionarioInstruccionesController pantalla) -> pantalla.inicializar(candidato.getLegajo()));
        } catch (Exception e) {
            e.printStackTrace();
            mostrarPopUpMensajeError("No se pudo abrir la pantalla del cuestionario");
        }
    }

    public void mostrarPopUpMensajeError(String error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("Error al ingresar");
        alert.setContentText(error);
        alert.showAndWait();
    }

    private void limpiarCampos() {
        txtClaveAcceso.clear();
        txtContrasenia.clear();
        txtNombreUsuario.clear();
        txtNroDocumento.clear();
    }
}
