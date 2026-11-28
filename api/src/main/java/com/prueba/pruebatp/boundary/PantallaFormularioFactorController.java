package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.FactorDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDeFactores;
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

/** Alta y modificación de factores. */
@Component
@Scope("prototype")
public class PantallaFormularioFactorController implements Initializable {

    private static final int MAX_NOMBRE = 70;
    private static final int MAX_DESCRIPCION = 255;

    private static final String MSG_OBLIGATORIO = "Este campo es obligatorio.";
    private static final String MSG_LONGITUD = "El campo excede su longitud máxima.";
    private static final String MSG_CODIGO_INVALIDO = "El código debe ser un número entero positivo.";

    @FXML private Label lblAvatar;
    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private Label lblNotaOrden;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombreFactor;
    @FXML private TextArea txtDescripcion;
    @FXML private ComboBox<CompetenciaDTO> drpCompetencia;
    @FXML private ComboBox<Integer> drpNroOrden;
    @FXML private Label lblErrorCodigo;
    @FXML private Label lblErrorCompetencia;
    @FXML private Label lblErrorNombre;
    @FXML private Label lblErrorOrden;
    @FXML private Label lblErrorDescripcion;
    @FXML private Button btnVolver;
    @FXML private Button btnAceptar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDeFactores gestorDeFactores;
    @Autowired
    private SesionActual sesionActual;

    private TipoModoFormulario modoActivo = TipoModoFormulario.ALTA;
    private boolean cargando = false; // evita recargar el orden mientras se inicializa el formulario

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        drpCompetencia.setConverter(new StringConverter<CompetenciaDTO>() {
            @Override public String toString(CompetenciaDTO c) { return c == null ? "" : c.getNombre(); }
            @Override public CompetenciaDTO fromString(String s) { return null; }
        });
        drpNroOrden.setConverter(new StringConverter<Integer>() {
            @Override public String toString(Integer n) { return n == null ? "" : String.valueOf(n); }
            @Override public Integer fromString(String s) { return null; }
        });
    }

    public void inicializar(TipoModoFormulario modo, FactorDTO datos) {
        this.modoActivo = modo;
        lblAvatar.setText(sesionActual.getInicialesUsuario());
        limpiarErrores();

        cargando = true;
        drpCompetencia.getItems().setAll(gestorDeFactores.obtenerCompetencias());

        if (modo == TipoModoFormulario.MODIFICACION && datos != null) {
            lblTitulo.setText("Modificar Factor");
            lblSubtitulo.setText("Modifique los datos del factor. El código y la competencia no pueden cambiarse.");
            txtCodigo.setText(String.valueOf(datos.getCodigo()));
            txtCodigo.setDisable(true);
            txtNombreFactor.setText(datos.getNombre());
            txtDescripcion.setText(datos.getDescripcion() == null ? "" : datos.getDescripcion());
            drpCompetencia.getItems().stream()
                    .filter(c -> c.getCodigo() == datos.getCodigoCompetencia())
                    .findFirst().ifPresent(drpCompetencia::setValue);
            drpCompetencia.setDisable(true);
            cargarOrdenes();
            drpNroOrden.setValue(datos.getNroOrden());
        } else {
            lblTitulo.setText("Alta de Factores");
            lblSubtitulo.setText("Complete los datos obligatorios (*) para registrar un nuevo factor.");
            txtCodigo.clear();
            txtCodigo.setDisable(false);
            txtNombreFactor.clear();
            txtDescripcion.clear();
            drpCompetencia.setDisable(false);
            drpCompetencia.setValue(null);
            drpNroOrden.getItems().clear();
            drpNroOrden.setValue(null);
            lblNotaOrden.setText("");
        }
        cargando = false;
    }

    @FXML
    public void escucharCambioCompetencia() {
        if (!cargando) {
            cargarOrdenes();
        }
    }

    // Carga los números de orden posibles para la competencia elegida
    private void cargarOrdenes() {
        CompetenciaDTO competencia = drpCompetencia.getValue();
        drpNroOrden.getItems().clear();
        drpNroOrden.setValue(null);
        if (competencia == null) {
            lblNotaOrden.setText("");
            return;
        }
        boolean esAlta = modoActivo == TipoModoFormulario.ALTA;
        List<Integer> ordenes = gestorDeFactores.obtenerOrdenesPosibles(competencia.getCodigo(), esAlta);
        drpNroOrden.getItems().setAll(ordenes);
        if (esAlta && !ordenes.isEmpty()) {
            drpNroOrden.setValue(ordenes.get(ordenes.size() - 1)); // por defecto, al final
        }
        lblNotaOrden.setText("El orden define en qué posición se evalúa el factor dentro de la competencia. "
                + "Si elige una posición ocupada, los factores siguientes se corren un lugar.");
    }

    @FXML
    public void escucharClickAceptar() {
        limpiarErrores();

        String codigoTexto = texto(txtCodigo);
        String nombre = texto(txtNombreFactor);
        String descripcion = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().trim();
        CompetenciaDTO competencia = drpCompetencia.getValue();
        Integer nroOrden = drpNroOrden.getValue();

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
        if (competencia == null) {
            mostrarError(lblErrorCompetencia, MSG_OBLIGATORIO);
            valido = false;
        }
        if (nroOrden == null) {
            mostrarError(lblErrorOrden, MSG_OBLIGATORIO);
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
                    ? gestorDeFactores.altaFactor(codigo, nombre, desc, competencia.getCodigo(), nroOrden, idUsuario)
                    : gestorDeFactores.modificarFactor(codigo, nombre, desc, nroOrden, idUsuario);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar el factor: " + e.getMessage());
            return;
        }

        switch (resultado) {
            case CODIGO_DUPLICADO -> mostrarError(lblErrorCodigo, "Ya existe un factor con ese código.");
            case NOMBRE_DUPLICADO -> mostrarError(lblErrorNombre,
                    "Ya existe un factor activo con ese nombre en la competencia.");
            case OK -> {
                if (modoActivo == TipoModoFormulario.ALTA) {
                    if (mostrarPopUpCargarOtroFactor(nombre)) {
                        inicializar(TipoModoFormulario.ALTA, null);
                    } else {
                        cerrarVentana();
                    }
                } else {
                    mostrarAviso(Alert.AlertType.INFORMATION, "Aviso",
                            "La operación ha culminado con éxito");
                    cerrarVentana();
                }
            }
            default -> mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar el factor.");
        }
    }

    @FXML
    public void escucharClickCancelar() {
        cerrarVentana();
    }

    // devuelve true si el consultor elige SI
    public boolean mostrarPopUpCargarOtroFactor(String nombre) {
        ButtonType si = new ButtonType("SI", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("NO", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "El factor " + nombre + " se ha creado correctamente ¿Desea cargar otro?", si, no);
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
        for (Label etiqueta : List.of(lblErrorCodigo, lblErrorCompetencia, lblErrorNombre, lblErrorOrden,
                lblErrorDescripcion)) {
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
