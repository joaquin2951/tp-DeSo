package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.FactorDTO;
import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDeRespuestaDTO;
import com.prueba.pruebatp.DTO.PreguntaDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoAltaPregunta;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorDePreguntas;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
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

/** Dar de alta pregunta y Modificar pregunta. */
@Component
@Scope("prototype")
public class PantallaFormularioPreguntaController implements Initializable {

    private static final int MAX_NOMBRE = 70;
    private static final int MAX_PREGUNTA = 500;
    private static final int MAX_DESCRIPCION = 1000;

    private static final String MSG020_01 = "Este campo es obligatorio.";
    private static final String MSG020_02 = "El campo excede su longitud máxima.";
    private static final String MSG020_05 =
            "Las ponderaciones deben ser positivas o cero y su suma debe ser igual a 10.";

    @FXML private Label lblAvatar;
    @FXML private Label lblCabecera;
    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private TextField txtNombrePregunta;
    @FXML private TextArea txtPregunta;
    @FXML private TextArea txtDescripcion;
    @FXML private ComboBox<CompetenciaDTO> drpCompetencia;
    @FXML private ComboBox<FactorDTO> drpFactor;
    @FXML private ComboBox<OpcionDeRespuestaDTO> drpOpcionRespuesta;

    @FXML private Label lblErrorNombre;
    @FXML private Label lblErrorPregunta;
    @FXML private Label lblErrorDescripcion;
    @FXML private Label lblErrorCompetencia;
    @FXML private Label lblErrorFactor;
    @FXML private Label lblErrorOpcionRespuesta;
    @FXML private Label lblErrorPonderacion;

    @FXML private TableView<OpcionDTO> tblOpciones;
    @FXML private TableColumn<OpcionDTO, Integer> colOrden;
    @FXML private TableColumn<OpcionDTO, String> colDescripcionOpcion;
    @FXML private TableColumn<OpcionDTO, Double> colPonderacion;

    @FXML private Button btnVolver;
    @FXML private Button btnGenerarConIA;
    @FXML private Button btnAceptar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorDePreguntas gestorDePreguntas;
    @Autowired
    private SesionActual sesionActual;

    private TipoModoFormulario modoActivo = TipoModoFormulario.ALTA;
    private PreguntaDTO preguntaEnEdicion; // solo en modo MODIFICACION

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        drpCompetencia.setConverter(new StringConverter<CompetenciaDTO>() {
            @Override public String toString(CompetenciaDTO c) { return c == null ? "" : c.getNombre(); }
            @Override public CompetenciaDTO fromString(String s) { return null; }
        });
        drpFactor.setConverter(new StringConverter<FactorDTO>() {
            @Override public String toString(FactorDTO f) { return f == null ? "" : f.getNombre(); }
            @Override public FactorDTO fromString(String s) { return null; }
        });
        drpOpcionRespuesta.setConverter(new StringConverter<OpcionDeRespuestaDTO>() {
            @Override public String toString(OpcionDeRespuestaDTO o) { return o == null ? "" : o.getNombre(); }
            @Override public OpcionDeRespuestaDTO fromString(String s) { return null; }
        });

        // grilla de opciones: la ponderación es editable (doble clic, Enter para confirmar)
        colOrden.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getOrdenVisualizacion()));
        colDescripcionOpcion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescripcion()));
        colPonderacion.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPonderacion()));
        colPonderacion.setCellFactory(TextFieldTableCell.forTableColumn(new StringConverter<Double>() {
            @Override
            public String toString(Double valor) {
                if (valor == null) return "";
                return valor == Math.rint(valor) ? String.valueOf(valor.intValue()) : valor.toString();
            }
            @Override
            public Double fromString(String texto) {
                try {
                    return Double.valueOf(texto.trim().replace(',', '.'));
                } catch (Exception e) {
                    return null; // valor inválido: el gestor lo rechaza como ponderación inválida
                }
            }
        }));
        colPonderacion.setOnEditCommit(e -> e.getRowValue().setPonderacion(e.getNewValue()));
        tblOpciones.setEditable(true);
    }

    public void inicializar(TipoModoFormulario modo, PreguntaDTO datos) {
        this.modoActivo = modo;
        this.preguntaEnEdicion = modo == TipoModoFormulario.MODIFICACION ? datos : null;
        lblAvatar.setText(sesionActual.getInicialesUsuario());
        limpiarErrores();
        tblOpciones.getItems().clear();

        if (modo == TipoModoFormulario.MODIFICACION && datos != null) {
            inicializarModificacion(datos);
            return;
        }

        // CU021 - alta
        lblCabecera.setText("⚡ Capit@l Humano — Dar de Alta Pregunta");
        lblTitulo.setText("Alta de Preguntas");
        lblSubtitulo.setText("Complete los datos obligatorios para registrar una nueva pregunta en el sistema.");
        btnGenerarConIA.setVisible(true);
        btnGenerarConIA.setManaged(true);
        drpCompetencia.setDisable(false);
        drpFactor.setDisable(false);

        txtNombrePregunta.clear();
        txtPregunta.clear();
        txtDescripcion.clear();

        drpCompetencia.getItems().setAll(gestorDePreguntas.obtenerCompetencias());
        drpCompetencia.setValue(null);   // dispara escucharCambioCompetencia
        drpOpcionRespuesta.getItems().setAll(gestorDePreguntas.obtenerOpcionesDeRespuesta());
        drpOpcionRespuesta.setValue(null); // dispara escucharCambioOpcionRespuesta
    }

    //modificación: competencia y factor son de solo lectura
    private void inicializarModificacion(PreguntaDTO datos) {
        lblCabecera.setText("⚡ Capit@l Humano — Modificar Pregunta");
        lblTitulo.setText("Modificar Pregunta");
        lblSubtitulo.setText("Modifique los datos que desee cambiar. La competencia y el factor no pueden cambiarse.");
        btnGenerarConIA.setVisible(false);
        btnGenerarConIA.setManaged(false);

        txtNombrePregunta.setText(datos.getNombre());
        txtPregunta.setText(datos.getPregunta());
        txtDescripcion.setText(datos.getDescripcion() == null ? "" : datos.getDescripcion());

        CompetenciaDTO competencia = new CompetenciaDTO(datos.getCodigoCompetencia(), datos.getNombreCompetencia(), "");
        FactorDTO factor = new FactorDTO(datos.getCodigoFactor(), datos.getNombreFactor(), "",
                datos.getNombreCompetencia(), datos.getCodigoCompetencia(), 0);
        drpCompetencia.getItems().setAll(competencia);
        drpCompetencia.setValue(competencia); // escucharCambioCompetencia no hace nada en modo MODIFICACION
        drpFactor.getItems().setAll(factor);
        drpFactor.setValue(factor);
        drpCompetencia.setDisable(true);
        drpFactor.setDisable(true);

        // opciones de respuesta activas; si la actual ya no figura (fue dada de baja) se conserva igual
        List<OpcionDeRespuestaDTO> disponibles = new ArrayList<>(gestorDePreguntas.obtenerOpcionesDeRespuesta());
        OpcionDeRespuestaDTO actual = disponibles.stream()
                .filter(o -> o.getIdOpcionDeRespuesta() == datos.getIdOpcionDeRespuesta())
                .findFirst().orElse(null);
        if (actual == null) {
            List<ItemOpcionDTO> items = datos.getOpciones().stream()
                    .map(o -> new ItemOpcionDTO(o.getIdItemOpcion(), o.getOrdenVisualizacion(), o.getDescripcion()))
                    .toList();
            actual = new OpcionDeRespuestaDTO(datos.getIdOpcionDeRespuesta(), datos.getNombreOpcionDeRespuesta(),
                    "", items);
            disponibles.add(actual);
        }
        drpOpcionRespuesta.getItems().setAll(disponibles);
        drpOpcionRespuesta.setValue(actual); // dispara escucharCambioOpcionRespuesta
    }

    @FXML
    public void escucharCambioCompetencia() {
        if (modoActivo == TipoModoFormulario.MODIFICACION) {
            return; // la competencia y el factor no se pueden cambiar
        }
        drpFactor.getItems().clear();
        drpFactor.setValue(null);
        CompetenciaDTO competencia = drpCompetencia.getValue();
        if (competencia != null) {
            drpFactor.getItems().setAll(gestorDePreguntas.obtenerFactoresPorCompetencia(competencia.getCodigo()));
        }
    }

    @FXML
    public void escucharCambioOpcionRespuesta() {
        OpcionDeRespuestaDTO seleccionada = drpOpcionRespuesta.getValue();
        List<OpcionDTO> filas = new ArrayList<>();
        if (seleccionada != null && preguntaEnEdicion != null
                && seleccionada.getIdOpcionDeRespuesta() == preguntaEnEdicion.getIdOpcionDeRespuesta()) {
            // misma opción de respuesta que ya tiene la pregunta: se muestran sus ponderaciones actuales
            for (OpcionDTO o : preguntaEnEdicion.getOpciones()) {
                filas.add(new OpcionDTO(o.getIdItemOpcion(), o.getOrdenVisualizacion(), o.getDescripcion(),
                        o.getPonderacion()));
            }
        } else if (seleccionada != null) {
            for (ItemOpcionDTO item : seleccionada.getItems()) {
                filas.add(new OpcionDTO(item.getIdItemOpcion(), item.getOrdenVisualizacion(),
                        item.getDescripcion(), 0.0));
            }
        }
        tblOpciones.getItems().setAll(filas);
    }

    @FXML
    public void escucharClickGenerarConIA() {
        mostrarAviso(Alert.AlertType.INFORMATION, "En construcción",
                "La generación de preguntas con IA todavía no está disponible.");
    }

    @FXML
    public void escucharClickCancelar() {
        cerrarVentana();
    }

    @FXML
    public void escucharClickVolver() {
        cerrarVentana();
    }

    @FXML
    public void escucharClickAceptar() {
        limpiarErrores();

        String nombre = txtNombrePregunta.getText() == null ? "" : txtNombrePregunta.getText().trim();
        String pregunta = txtPregunta.getText() == null ? "" : txtPregunta.getText().trim();
        String descripcion = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().trim();
        CompetenciaDTO competencia = drpCompetencia.getValue();
        FactorDTO factor = drpFactor.getValue();
        OpcionDeRespuestaDTO opcionDeRespuesta = drpOpcionRespuesta.getValue();

        //datos obligatorios y longitudes: se informan TODOS los errores a la vez
        boolean valido = true;
        valido &= validarTexto(lblErrorNombre, nombre, MAX_NOMBRE, true);
        valido &= validarTexto(lblErrorPregunta, pregunta, MAX_PREGUNTA, true);
        valido &= validarTexto(lblErrorDescripcion, descripcion, MAX_DESCRIPCION, false);
        valido &= validarSeleccion(lblErrorCompetencia, competencia != null);
        valido &= validarSeleccion(lblErrorFactor, factor != null);
        valido &= validarSeleccion(lblErrorOpcionRespuesta, opcionDeRespuesta != null);
        if (!valido) {
            return;
        }

        ResultadoAltaPregunta resultado;
        try {
            String desc = descripcion.isEmpty() ? null : descripcion;
            int idUsuario = sesionActual.getUsuarioLogueado().getIdUsuario();
            List<OpcionDTO> opciones = new ArrayList<>(tblOpciones.getItems());
            resultado = modoActivo == TipoModoFormulario.ALTA
                    ? gestorDePreguntas.altaPregunta(nombre, pregunta, desc, factor.getCodigo(),
                            opcionDeRespuesta.getIdOpcionDeRespuesta(), opciones, idUsuario)
                    : gestorDePreguntas.modificarPregunta(preguntaEnEdicion.getIdPregunta(), nombre, pregunta, desc,
                            opcionDeRespuesta.getIdOpcionDeRespuesta(), opciones, idUsuario);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar la pregunta: " + e.getMessage());
            return;
        }

        switch (resultado) {
            case PONDERACIONES_INVALIDAS -> mostrarError(lblErrorPonderacion, MSG020_05);
            case PREGUNTA_DUPLICADA -> {
                mostrarAviso(Alert.AlertType.INFORMATION, "Aviso",
                        "La pregunta realizada ya existe para la competencia " + competencia.getNombre()
                                + " y el factor " + factor.getNombre() + "."); // MSG020_03
                txtNombrePregunta.requestFocus(); // CU022 2.C.2: foco en el campo Nombre
            }
            case OK -> {
                if (modoActivo == TipoModoFormulario.MODIFICACION) {
                    mostrarAviso(Alert.AlertType.INFORMATION, "Aviso", "La operación ha culminado con éxito");
                    cerrarVentana(); // vuelve al CU020
                } else if (mostrarPopUpCargarOtraPregunta(nombre)) {
                    inicializar(TipoModoFormulario.ALTA, null); // el CU reinicia desde el paso 1
                } else {
                    cerrarVentana(); // vuelve al CU020
                }
            }
        }
    }

    //devuelve true si el consultor elige SI
    public boolean mostrarPopUpCargarOtraPregunta(String nombrePregunta) {
        ButtonType si = new ButtonType("SI", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("NO", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "La Pregunta " + nombrePregunta + " se ha creado correctamente ¿Desea cargar otra?", si, no);
        alert.setTitle("Aviso");
        alert.setHeaderText(null);
        Optional<ButtonType> respuesta = alert.showAndWait();
        return respuesta.isPresent() && respuesta.get() == si;
    }


    private boolean validarTexto(Label etiquetaError, String valor, int maximo, boolean obligatorio) {
        if (obligatorio && valor.isEmpty()) {
            mostrarError(etiquetaError, MSG020_01);
            return false;
        }
        if (valor.length() > maximo) {
            mostrarError(etiquetaError, MSG020_02);
            return false;
        }
        return true;
    }

    private boolean validarSeleccion(Label etiquetaError, boolean haySeleccion) {
        if (!haySeleccion) {
            mostrarError(etiquetaError, MSG020_01);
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
        for (Label etiqueta : List.of(lblErrorNombre, lblErrorPregunta, lblErrorDescripcion, lblErrorCompetencia,
                lblErrorFactor, lblErrorOpcionRespuesta, lblErrorPonderacion)) {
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
