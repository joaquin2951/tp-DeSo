package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoCompetencia;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDeCompetencias;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/** Alta y modificación de competencias. */
@Component
@Scope("prototype")
public class PantallaFormularioCompetenciaController implements Initializable {

    private static final int MAX_NOMBRE = 70;
    private static final int MAX_DESCRIPCION = 255;

    private static final String MSG_OBLIGATORIO = "Este campo es obligatorio.";
    private static final String MSG_LONGITUD = "El campo excede su longitud máxima.";
    private static final String MSG_CODIGO_INVALIDO = "El código debe ser un número entero positivo.";

    @FXML private Label lblAvatar;
    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombreCompetencia;
    @FXML private TextArea txtDescripcion;
    @FXML private ComboBox<TipoCompetencia> drpTipo;
    @FXML private Label lblErrorCodigo;
    @FXML private Label lblErrorNombre;
    @FXML private Label lblErrorTipo;
    @FXML private Label lblErrorDescripcion;
    @FXML private Button btnVolver;
    @FXML private Button btnAceptar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDeCompetencias gestorDeCompetencias;
    @Autowired
    private SesionActual sesionActual;

    private TipoModoFormulario modoActivo = TipoModoFormulario.ALTA;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        drpTipo.setConverter(new StringConverter<TipoCompetencia>() {
            @Override
            public String toString(TipoCompetencia t) {
                if (t == null) return "";
                return t == TipoCompetencia.TECNICA ? "Técnica" : "Actitudinal";
            }
            @Override public TipoCompetencia fromString(String s) { return null; }
        });
        drpTipo.getItems().setAll(TipoCompetencia.values());
    }

    public void inicializar(TipoModoFormulario modo, CompetenciaDTO datos) {
        this.modoActivo = modo;
        lblAvatar.setText(sesionActual.getInicialesUsuario());
        limpiarErrores();

        if (modo == TipoModoFormulario.MODIFICACION && datos != null) {
            lblTitulo.setText("Modificar Competencia");
            lblSubtitulo.setText("Modifique los datos de la competencia. El código no puede cambiarse.");
            txtCodigo.setText(String.valueOf(datos.getCodigo()));
            txtCodigo.setDisable(true);
            txtNombreCompetencia.setText(datos.getNombre());
            txtDescripcion.setText(datos.getDescripcion() == null ? "" : datos.getDescripcion());
            drpTipo.setValue(datos.getTipo());
        } else {
            lblTitulo.setText("Alta de Competencias");
            lblSubtitulo.setText("Complete los datos obligatorios (*) para registrar una nueva competencia.");
            txtCodigo.clear();
            txtCodigo.setDisable(false);
            txtNombreCompetencia.clear();
            txtDescripcion.clear();
            drpTipo.setValue(null);
        }
    }

    @FXML
    public void escucharClickAceptar() {
        limpiarErrores();

        String codigoTexto = texto(txtCodigo);
        String nombre = texto(txtNombreCompetencia);
        String descripcion = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().trim();
        TipoCompetencia tipo = drpTipo.getValue();

        // se informan TODOS los errores a la vez
        boolean valido = true;
        Integer codigo = null;
        if (codigoTexto.isEmpty()) {
            mostrarError(lblErrorCodigo, MSG_OBLIGATORIO);
            valido = false;
        } else if (!codigoTexto.matches("\\d{1,9}") || Integer.parseInt(codigoTexto) <= 0) {
            mostrarError(lblErrorCodigo, MSG_CODIGO_INVALIDO);
            valido = false;
        } else {
            codigo = Integer.parseInt(codigoTexto);
        }
        valido &= validarTexto(lblErrorNombre, nombre, MAX_NOMBRE, true);
        valido &= validarTexto(lblErrorDescripcion, descripcion, MAX_DESCRIPCION, false);
        if (tipo == null) {
            mostrarError(lblErrorTipo, MSG_OBLIGATORIO);
            valido = false;
        }
        if (!valido) {
            return;
        }

        ResultadoABM resultado;
        try {
            int idUsuario = sesionActual.getUsuarioLogueado().getIdUsuario();
            String desc = descripcion.isEmpty() ? null : descripcion;
            resultado = modoActivo == TipoModoFormulario.ALTA
                    ? gestorDeCompetencias.altaCompetencia(codigo, nombre, desc, tipo, idUsuario)
                    : gestorDeCompetencias.modificarCompetencia(codigo, nombre, desc, tipo, idUsuario);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar la competencia: " + e.getMessage());
            return;
        }

        switch (resultado) {
            case CODIGO_DUPLICADO -> mostrarError(lblErrorCodigo, "Ya existe una competencia con ese código.");
            case NOMBRE_DUPLICADO -> mostrarError(lblErrorNombre, "Ya existe una competencia activa con ese nombre.");
            case OK -> {
                if (modoActivo == TipoModoFormulario.ALTA) {
                    if (mostrarPopUpCargarOtraCompetencia(nombre)) {
                        inicializar(TipoModoFormulario.ALTA, null); // vuelve a empezar
                    } else {
                        cerrarVentana();
                    }
                } else {
                    mostrarAviso(Alert.AlertType.INFORMATION, "Aviso",
                            "La operación ha culminado con éxito");
                    cerrarVentana();
                }
            }
            default -> mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar la competencia.");
        }
    }

    @FXML
    public void escucharClickCancelar() {
        cerrarVentana();
    }

    // devuelve true si el consultor elige SI
    public boolean mostrarPopUpCargarOtraCompetencia(String nombre) {
        ButtonType si = new ButtonType("SI", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("NO", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "La competencia " + nombre + " se ha creado correctamente ¿Desea cargar otra?", si, no);
        alert.setTitle("Aviso");
        alert.setHeaderText(null);
        Optional<ButtonType> respuesta = alert.showAndWait();
        return respuesta.isPresent() && respuesta.get() == si;
    }

    private String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private boolean validarTexto(Label etiquetaError, String valor, int maximo, boolean obligatorio) {
        if (obligatorio && valor.isEmpty()) {
            mostrarError(etiquetaError, MSG_OBLIGATORIO);
            return false;
        }
        if (valor.length() > maximo) {
            mostrarError(etiquetaError, MSG_LONGITUD);
            return false;
        }
        return true;
    }

    private void mostrarError(Label etiqueta, String mensaje) {
        etiqueta.setText(mensaje);
        etiqueta.setVisible(true);
        etiqueta.setManaged(true);
    }

    private void limpiarErrores() {
        for (Label etiqueta : List.of(lblErrorCodigo, lblErrorNombre, lblErrorTipo, lblErrorDescripcion)) {
            etiqueta.setText("");
            etiqueta.setVisible(false);
            etiqueta.setManaged(false);
        }
    }

    private void cerrarVentana() {
        ((Stage) btnCancelar.getScene().getWindow()).close();
    }

    private void mostrarAviso(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
