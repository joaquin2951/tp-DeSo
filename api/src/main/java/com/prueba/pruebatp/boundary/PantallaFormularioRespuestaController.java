package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDeRespuestaDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoModoFormulario;
import com.prueba.pruebatp.services.GestorOpcionesDeRespuestas;
import javafx.beans.property.SimpleBooleanProperty;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/** Alta y modificación de opciones de respuesta */
@Component
@Scope("prototype")
public class PantallaFormularioRespuestaController implements Initializable {

    private static final int MAX_NOMBRE = 70;
    private static final int MAX_DESCRIPCION = 255;
    private static final int MAX_ITEM = 100;
    private static final int MINIMO_ITEMS = 2;

    private static final String MSG_OBLIGATORIO = "Este campo es obligatorio.";
    private static final String MSG_LONGITUD = "El campo excede su longitud máxima.";

    @FXML private Label lblAvatar;
    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private Label lblAvisoEnUso;
    @FXML private TextField txtNombre;
    @FXML private TextArea txtDescripcion;
    @FXML private TextField txtNuevoItem;
    @FXML private HBox boxNuevoItem;
    @FXML private HBox boxMoverItems;
    @FXML private Label lblErrorNombre;
    @FXML private Label lblErrorDescripcion;
    @FXML private Label lblErrorItems;
    @FXML private TableView<ItemOpcionDTO> tblOpciones;
    @FXML private TableColumn<ItemOpcionDTO, Integer> colOrden;
    @FXML private TableColumn<ItemOpcionDTO, String> colDescripcionItem;
    @FXML private Button btnAgregarItem;
    @FXML private Button btnSubirItem;
    @FXML private Button btnBajarItem;
    @FXML private Button btnQuitarItem;
    @FXML private Button btnVolver;
    @FXML private Button btnAceptar;
    @FXML private Button btnCancelar;

    @Autowired
    private GestorOpcionesDeRespuestas gestorOpciones;
    @Autowired
    private SesionActual sesionActual;

    private TipoModoFormulario modoActivo = TipoModoFormulario.ALTA;
    private int idOpcionEnEdicion = 0;
    private final ObservableList<ItemOpcionDTO> items = FXCollections.observableArrayList();
    //true cuando hay preguntas que usan la opción: no se pueden agregar, quitar ni reordenar ítems
    private final SimpleBooleanProperty estructuraBloqueada = new SimpleBooleanProperty(false);
    //en la modificación nunca se pueden agregar ni quitar ítems
    private final SimpleBooleanProperty sinAgregarNiQuitar = new SimpleBooleanProperty(false);

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        tblOpciones.setItems(items);
        tblOpciones.setEditable(true);
        colOrden.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getOrdenVisualizacion()));
        colOrden.setSortable(false);
        colDescripcionItem.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescripcion()));
        colDescripcionItem.setSortable(false);
        colDescripcionItem.setCellFactory(TextFieldTableCell.forTableColumn());
        colDescripcionItem.setOnEditCommit(e -> {
            e.getRowValue().setDescripcion(e.getNewValue() == null ? "" : e.getNewValue().trim().toUpperCase());
            tblOpciones.refresh();
        });

        // agregar y quitar solo en el alta; mover solo si ninguna pregunta usa la opción
        txtNuevoItem.disableProperty().bind(sinAgregarNiQuitar);
        btnAgregarItem.disableProperty().bind(sinAgregarNiQuitar);
        var sinSeleccion = tblOpciones.getSelectionModel().selectedItemProperty().isNull();
        btnSubirItem.disableProperty().bind(sinSeleccion.or(estructuraBloqueada));
        btnBajarItem.disableProperty().bind(sinSeleccion.or(estructuraBloqueada));
        btnQuitarItem.disableProperty().bind(sinSeleccion.or(sinAgregarNiQuitar));
    }

    public void inicializar(TipoModoFormulario modo, OpcionDeRespuestaDTO datos) {
        this.modoActivo = modo;
        lblAvatar.setText(sesionActual.getInicialesUsuario());
        limpiarErrores();
        txtNuevoItem.clear();
        items.clear();

        if (modo == TipoModoFormulario.MODIFICACION && datos != null) {
            idOpcionEnEdicion = datos.getIdOpcionDeRespuesta();
            lblTitulo.setText("Modificar Opción de Respuesta");
            lblSubtitulo.setText("Modifique los datos de la opción de respuesta. El nombre no puede cambiarse.");
            txtNombre.setText(datos.getNombre());
            txtNombre.setDisable(true);
            txtDescripcion.setText(datos.getDescripcion() == null ? "" : datos.getDescripcion());
            for (ItemOpcionDTO i : datos.getItems()) {
                items.add(new ItemOpcionDTO(i.getIdItemOpcion(), i.getOrdenVisualizacion(), i.getDescripcion()));
            }
            estructuraBloqueada.set(datos.isEstructuraBloqueada());
            sinAgregarNiQuitar.set(true);
            lblAvisoEnUso.setText(datos.isEstructuraBloqueada()
                    ? "Esta opción de respuesta está siendo usada por preguntas: solo puede modificar la "
                      + "descripción de sus ítems. No se pueden agregar, quitar ni reordenar."
                    : "En la modificación no se pueden agregar ni quitar ítems: puede cambiar su descripción "
                      + "y su orden.");
            lblAvisoEnUso.setVisible(true);
            lblAvisoEnUso.setManaged(true);
        } else {
            idOpcionEnEdicion = 0;
            lblTitulo.setText("Alta de Opciones de Respuesta");
            lblSubtitulo.setText("Complete los datos obligatorios (*) y cargue al menos dos ítems de respuesta.");
            txtNombre.clear();
            txtNombre.setDisable(false);
            txtDescripcion.clear();
            estructuraBloqueada.set(false);
            sinAgregarNiQuitar.set(false);
            lblAvisoEnUso.setVisible(false);
            lblAvisoEnUso.setManaged(false);
        }
    }

    @FXML
    public void escucharClickAgregarItem() {
        if (sinAgregarNiQuitar.get()) return;
        String descripcion = txtNuevoItem.getText() == null ? "" : txtNuevoItem.getText().trim();
        ocultar(lblErrorItems);
        if (descripcion.isEmpty()) {
            mostrarError(lblErrorItems, "Ingrese la descripción del ítem que desea agregar.");
            return;
        }
        if (descripcion.length() > MAX_ITEM) {
            mostrarError(lblErrorItems, "La descripción del ítem excede su longitud máxima (" + MAX_ITEM + ").");
            return;
        }
        if (descripcionRepetida(descripcion, null)) {
            mostrarError(lblErrorItems, "Ya existe un ítem con la descripción " + descripcion + "."); // CU029 2.D
            txtNuevoItem.requestFocus();
            return;
        }
        items.add(new ItemOpcionDTO(0, items.size() + 1, descripcion));
        txtNuevoItem.clear();
        txtNuevoItem.requestFocus();
    }

    @FXML
    public void escucharClickQuitarItem() {
        int indice = tblOpciones.getSelectionModel().getSelectedIndex();
        if (indice < 0 || sinAgregarNiQuitar.get()) return;
        items.remove(indice);
        renumerar();
    }

    @FXML
    public void escucharClickSubirItem() {
        mover(-1);
    }

    @FXML
    public void escucharClickBajarItem() {
        mover(1);
    }

    private void mover(int desplazamiento) {
        int indice = tblOpciones.getSelectionModel().getSelectedIndex();
        int destino = indice + desplazamiento;
        if (indice < 0 || destino < 0 || destino >= items.size() || estructuraBloqueada.get()) return;
        ItemOpcionDTO item = items.remove(indice);
        items.add(destino, item);
        renumerar();
        tblOpciones.getSelectionModel().select(destino);
    }

    // el orden de visualización es la posición en la grilla (1, 2, 3...)
    private void renumerar() {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setOrdenVisualizacion(i + 1);
        }
        tblOpciones.refresh();
    }

    @FXML
    public void escucharClickAceptar() {
        limpiarErrores();

        String nombre = texto(txtNombre);
        String descripcion = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().trim();

        // se informan TODOS los errores a la vez
        boolean valido = true;
        valido &= validarTexto(lblErrorNombre, nombre, MAX_NOMBRE, true);
        valido &= validarTexto(lblErrorDescripcion, descripcion, MAX_DESCRIPCION, false);
        valido &= validarItems();
        if (!valido) {
            return;
        }

        ResultadoABM resultado;
        try {
            int idUsuario = sesionActual.getUsuarioLogueado().getIdUsuario();
            String desc = descripcion.isEmpty() ? null : descripcion;
            List<ItemOpcionDTO> itemsAEnviar = new ArrayList<>(items);
            resultado = modoActivo == TipoModoFormulario.ALTA
                    ? gestorOpciones.altaOpcion(nombre, desc, itemsAEnviar, idUsuario)
                    : gestorOpciones.modificarOpcion(idOpcionEnEdicion, desc, itemsAEnviar, idUsuario);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar la opción de respuesta: " + e.getMessage());
            return;
        }

        switch (resultado) {
            case NOMBRE_DUPLICADO -> mostrarError(lblErrorNombre, "Ya existe una opción de respuesta con ese nombre.");
            case EN_USO -> mostrarError(lblErrorItems, "La opción de respuesta está siendo usada por preguntas: "
                    + "no se pueden reordenar sus ítems.");
            case OK -> {
                if (modoActivo == TipoModoFormulario.ALTA) {
                    if (mostrarPopUpCargarOtraOpcionRespuesta(nombre)) {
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
            default -> mostrarAviso(Alert.AlertType.ERROR, "Error", "No se pudo guardar la opción de respuesta.");
        }
    }

    @FXML
    public void escucharClickCancelar() {
        cerrarVentana();
    }

    // devuelve true si el consultor elige SI
    public boolean mostrarPopUpCargarOtraOpcionRespuesta(String nombre) {
        ButtonType si = new ButtonType("SI", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("NO", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "La opción de respuesta " + nombre + " se ha creado correctamente ¿Desea cargar otra?", si, no);
        alert.setTitle("Aviso");
        alert.setHeaderText(null);
        Optional<ButtonType> respuesta = alert.showAndWait();
        return respuesta.isPresent() && respuesta.get() == si;
    }


    private boolean validarItems() {
        if (items.size() < MINIMO_ITEMS) {
            mostrarError(lblErrorItems, "Debe cargar al menos " + MINIMO_ITEMS + " ítems de respuesta.");
            return false;
        }
        for (ItemOpcionDTO i : items) {
            String d = i.getDescripcion() == null ? "" : i.getDescripcion().trim();
            if (d.isEmpty() || d.length() > MAX_ITEM) {
                mostrarError(lblErrorItems, "Todos los ítems deben tener descripción (máximo " + MAX_ITEM
                        + " caracteres).");
                return false;
            }
            // CU029 2.D / CU030 2.C: descripciones repetidas
            if (descripcionRepetida(d, i)) {
                mostrarError(lblErrorItems, "La descripción del ítem " + d + " está repetida: cada ítem debe "
                        + "tener una descripción distinta.");
                tblOpciones.getSelectionModel().select(i);
                return false;
            }
        }
        return true;
    }

    private boolean descripcionRepetida(String descripcion, ItemOpcionDTO excluido) {
        for (ItemOpcionDTO otro : items) {
            if (otro != excluido && otro.getDescripcion() != null
                    && otro.getDescripcion().trim().equalsIgnoreCase(descripcion.trim())) {
                return true;
            }
        }
        return false;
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
        for (Label etiqueta : List.of(lblErrorNombre, lblErrorDescripcion, lblErrorItems)) {
            ocultar(etiqueta);
        }
        ocultar(lblAvisoEnUso);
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
