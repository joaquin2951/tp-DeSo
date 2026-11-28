package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDePuestos;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/** Alta y modificación de puestos. */
@Component
@Scope("prototype")
public class PantallaFormularioPuestoController implements Initializable {

    private static final int MAX_NOMBRE = 70;
    private static final int MAX_EMPRESA = 70;
    private static final int MAX_DESCRIPCION = 255;
    private static final double PUNTAJE_MAXIMO = 10.0;

    private static final String MSG_OBLIGATORIO = "Este campo es obligatorio.";
    private static final String MSG_LONGITUD = "El campo excede su longitud máxima.";
    private static final String MSG_CODIGO_INVALIDO = "El código debe ser un número entero positivo.";
    private static final String MSG_PUNTAJE_INVALIDO = "El puntaje mínimo debe ser un número entre 0 y 10.";

    @FXML private Label lblAvatar;
    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombrePuesto;
    @FXML private TextArea txtDescripcion;
    @FXML private ComboBox<String> drpEmpresa;
    @FXML private ComboBox<CompetenciaDTO> drpCompetencia;
    @FXML private TextField txtPuntajeMinimo;
    @FXML private Label lblErrorCodigo;
    @FXML private Label lblErrorEmpresa;
    @FXML private Label lblErrorNombre;
    @FXML private Label lblErrorDescripcion;
    @FXML private Label lblErrorCompetencias;
    @FXML private TableView<PuestoCompetenciaDTO> tblCompetencia;
    @FXML private TableColumn<PuestoCompetenciaDTO, String> colCompetencia;
    @FXML private TableColumn<PuestoCompetenciaDTO, Double> colPuntajeMinimo;
    @FXML private Button btnAgregarCompetencia;
    @FXML private Button btnSacarCompetencia;
    @FXML private Button btnVolver;
    @FXML private Button btnAceptar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDePuestos gestorDePuestos;
    @Autowired
    private SesionActual sesionActual;

    private TipoModoFormulario modoActivo = TipoModoFormulario.ALTA;
    private List<CompetenciaDTO> todasLasCompetencias = new ArrayList<>();
    private final ObservableList<PuestoCompetenciaDTO> caracteristicas = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        drpCompetencia.setConverter(new StringConverter<CompetenciaDTO>() {
            @Override public String toString(CompetenciaDTO c) { return c == null ? "" : c.getNombre(); }
            @Override public CompetenciaDTO fromString(String s) { return null; }
        });

        tblCompetencia.setItems(caracteristicas);
        tblCompetencia.setEditable(true);
        colCompetencia.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompetencia()));
        colCompetencia.setSortable(false);
        colPuntajeMinimo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPuntajeMinimo()));
        colPuntajeMinimo.setSortable(false);
        colPuntajeMinimo.setCellFactory(TextFieldTableCell.forTableColumn(new StringConverter<Double>() {
            @Override
            public String toString(Double valor) {
                if (valor == null) return "";
                return valor == Math.rint(valor) ? String.valueOf(valor.intValue()) : valor.toString();
            }
            @Override
            public Double fromString(String texto) {
                return parsearPuntaje(texto); // null si es inválido: se informa al presionar Aceptar
            }
        }));
        colPuntajeMinimo.setOnEditCommit(e -> {
            e.getRowValue().setPuntajeMinimo(e.getNewValue());
            tblCompetencia.refresh();
        });

        btnSacarCompetencia.disableProperty().bind(tblCompetencia.getSelectionModel().selectedItemProperty().isNull());
    }

    public void inicializar(TipoModoFormulario modo, PuestoDTO datos) {
        this.modoActivo = modo;
        lblAvatar.setText(sesionActual.getInicialesUsuario());
        limpiarErrores();

        todasLasCompetencias = gestorDePuestos.obtenerCompetencias();
        drpEmpresa.getItems().setAll(gestorDePuestos.obtenerEmpresas());
        caracteristicas.clear();
        txtPuntajeMinimo.clear();

        if (modo == TipoModoFormulario.MODIFICACION && datos != null) {
            lblTitulo.setText("Modificar Puesto");
            lblSubtitulo.setText("Modifique los datos del puesto. El código no puede cambiarse.");
            txtCodigo.setText(String.valueOf(datos.getCodigo()));
            txtCodigo.setDisable(true);
            txtNombrePuesto.setText(datos.getNombre());
            txtDescripcion.setText(datos.getDescripcion() == null ? "" : datos.getDescripcion());
            drpEmpresa.setValue(datos.getNombreEmpresa());
            for (PuestoCompetenciaDTO c : datos.getCompetencias()) {
                caracteristicas.add(new PuestoCompetenciaDTO(c.getCodigoCompetencia(), c.getNombreCompetencia(),
                        c.getPuntajeMinimo()));
            }
        } else {
            lblTitulo.setText("Alta de Puestos");
            lblSubtitulo.setText("Complete los datos obligatorios (*) y agregue al menos una competencia requerida.");
            txtCodigo.clear();
            txtCodigo.setDisable(false);
            txtNombrePuesto.clear();
            txtDescripcion.clear();
            drpEmpresa.setValue(null);
        }
        recargarCompetenciasDisponibles();
    }

    // El desplegable solo ofrece las competencias que todavía no están en la grilla
    private void recargarCompetenciasDisponibles() {
        List<CompetenciaDTO> disponibles = new ArrayList<>();
        for (CompetenciaDTO c : todasLasCompetencias) {
            boolean yaAgregada = caracteristicas.stream()
                    .anyMatch(x -> x.getCodigoCompetencia() == c.getCodigo());
            if (!yaAgregada) {
                disponibles.add(c);
            }
        }
        drpCompetencia.getItems().setAll(disponibles);
        drpCompetencia.setValue(null);
    }

    @FXML
    public void escucharClickAgregarCompetencia() {
        ocultar(lblErrorCompetencias);
        CompetenciaDTO competencia = drpCompetencia.getValue();
        if (competencia == null) {
            mostrarError(lblErrorCompetencias, "Seleccione la competencia que desea agregar.");
            return;
        }
        Double puntaje = parsearPuntaje(txtPuntajeMinimo.getText());
        if (puntaje == null) {
            mostrarError(lblErrorCompetencias, MSG_PUNTAJE_INVALIDO);
            return;
        }
        caracteristicas.add(new PuestoCompetenciaDTO(competencia.getCodigo(), competencia.getNombre(), puntaje));
        txtPuntajeMinimo.clear();
        recargarCompetenciasDisponibles();
    }

    @FXML
    public void escucharClickSacarCompetencia() {
        PuestoCompetenciaDTO seleccionada = tblCompetencia.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;
        caracteristicas.remove(seleccionada);
        recargarCompetenciasDisponibles();
    }

    @FXML
    public void escucharClickAceptar() {
        limpiarErrores();

        String codigoTexto = texto(txtCodigo);
        String nombre = texto(txtNombrePuesto);
        String empresa = drpEmpresa.getEditor().getText() == null ? "" : drpEmpresa.getEditor().getText().trim();
        String descripcion = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().trim();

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
        valido &= validarTexto(lblErrorEmpresa, empresa, MAX_EMPRESA, true);
        valido &= validarTexto(lblErrorDescripcion, descripcion, MAX_DESCRIPCION, false);
        valido &= validarCompetencias();
        if (!valido) {
            return;
        }

        ResultadoABM resultado;
        try {
            int idUsuario = sesionActual.getUsuarioLogueado().getIdUsuario();
            String desc = descripcion.isEmpty() ? null : descripcion;
            List<PuestoCompetenciaDTO> aEnviar = new ArrayList<>(caracteristicas);
            resultado = modoActivo == TipoModoFormulario.ALTA
                    ? gestorDePuestos.altaPuesto(codigo, nombre, desc, empresa, aEnviar, idUsuario)
                    : gestorDePuestos.modificarPuesto(codigo, nombre, desc, empresa, aEnviar, idUsuario);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar el puesto: " + e.getMessage());
            return;
        }

        switch (resultado) {
            case CODIGO_DUPLICADO -> mostrarError(lblErrorCodigo, "Ya existe un puesto con ese código.");
            case NOMBRE_DUPLICADO -> {
                mostrarError(lblErrorNombre, "Ya existe un puesto activo con ese nombre en la empresa.");
                txtNombrePuesto.requestFocus(); // CU010 2.B.2
            }
            case EN_USO -> {
                // CU010 2.C
                mostrarAviso(Alert.AlertType.WARNING, "Aviso", "Ya existen cuestionarios generados para el puesto "
                        + nombre + ": no se pueden agregar ni quitar competencias. Sí puede modificar sus "
                        + "puntajes mínimos.");
                txtNombrePuesto.requestFocus(); // CU010 2.C.2
            }
            case OK -> {
                if (modoActivo == TipoModoFormulario.ALTA) {
                    if (mostrarPopUpCargarOtroPuesto(nombre)) {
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
            default -> mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar el puesto.");
        }
    }

    @FXML
    public void escucharClickCancelar() {
        cerrarVentana();
    }

    // devuelve true si el consultor elige SI
    public boolean mostrarPopUpCargarOtroPuesto(String nombre) {
        ButtonType si = new ButtonType("SI", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("NO", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "El puesto " + nombre + " se ha creado correctamente ¿Desea cargar otro?", si, no);
        alert.setTitle("Aviso");
        alert.setHeaderText(null);
        Optional<ButtonType> respuesta = alert.showAndWait();
        return respuesta.isPresent() && respuesta.get() == si;
    }


    private boolean validarCompetencias() {
        if (caracteristicas.isEmpty()) {
            mostrarError(lblErrorCompetencias, "Debe agregar al menos una competencia requerida.");
            return false;
        }
        for (PuestoCompetenciaDTO c : caracteristicas) {
            Double p = c.getPuntajeMinimo();
            if (p == null || p < 0 || p > PUNTAJE_MAXIMO) {
                mostrarError(lblErrorCompetencias, MSG_PUNTAJE_INVALIDO + " (revise " + c.getNombreCompetencia() + ")");
                return false;
            }
        }
        return true;
    }

    // Acepta coma o punto decimal. Devuelve null si no es un número entre 0 y 10.
    private Double parsearPuntaje(String texto) {
        try {
            double valor = Double.parseDouble(texto.trim().replace(',', '.'));
            return valor >= 0 && valor <= PUNTAJE_MAXIMO ? valor : null;
        } catch (Exception e) {
            return null;
        }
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

    private void ocultar(Label etiqueta) {
        etiqueta.setText("");
        etiqueta.setVisible(false);
        etiqueta.setManaged(false);
    }

    private void limpiarErrores() {
        for (Label etiqueta : List.of(lblErrorCodigo, lblErrorEmpresa, lblErrorNombre, lblErrorDescripcion,
                lblErrorCompetencias)) {
            ocultar(etiqueta);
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
