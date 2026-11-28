package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.LineaOrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.OrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.sesion.SesionActual;
import com.prueba.pruebatp.services.GestorDeOrdenDeMerito;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/* Reporte del Orden de Mérito. */
@Component
@Scope("prototype")
public class PantallaEmitirOrdenDeMeritoController {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    @FXML private Label lblAvatar;
    @FXML private Label lblPuesto;
    @FXML private Label lblEmpresa;
    @FXML private ListView<String> lstEvaluaciones;
    @FXML private Label lblFechaEmision;
    @FXML private Label lblEmitidoPor;
    @FXML private Label lblLeyendaEstado;
    @FXML private Button btnImprimir;
    @FXML private Button btnCancelar;

    @FXML private TableView<LineaOrdenDeMeritoDTO> tblAprobados;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApPosicion;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApTipoDoc;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApNroDoc;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApApellido;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApNombre;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApPuntaje;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApFechaInicio;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApFechaFin;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colApAccesos;

    @FXML private TableView<LineaOrdenDeMeritoDTO> tblNoAprobados;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApPosicion;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApTipoDoc;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApNroDoc;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApApellido;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApNombre;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApPuntaje;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApFechaInicio;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApFechaFin;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colNoApAccesos;

    @FXML private TableView<LineaOrdenDeMeritoDTO> tblResto;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResEstado;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResTipoDoc;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResNroDoc;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResApellido;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResNombre;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResFechaInicio;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResUltimoIngreso;
    @FXML private TableColumn<LineaOrdenDeMeritoDTO, String> colResAccesos;

    @Autowired
    private GestorDeOrdenDeMerito gestorDeOrdenDeMerito;
    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    private OrdenDeMeritoDTO orden;

    public void inicializar(OrdenDeMeritoDTO orden) {
        this.orden = orden;
        lblAvatar.setText(sesionActual.getInicialesUsuario());

        lblPuesto.setText(orden.getCodigoPuesto() + " - " + orden.getNombrePuesto());
        lblEmpresa.setText(orden.getNombreEmpresa());
        lstEvaluaciones.getItems().setAll(orden.getEvaluaciones());
        lblFechaEmision.setText("Fecha de emisión: " + orden.getFechaGeneracion().format(FECHA));
        var usuario = sesionActual.getUsuarioLogueado();
        lblEmitidoPor.setText("Emitido por: " + (usuario == null ? "-" : usuario.getApellido() + ", " + usuario.getNombre()));
        lblLeyendaEstado.setText("Estado: A = Activo, E = En proceso, I = Incompleto, S = Sin contestar");

        renderizarTablaRanking();
    }

    public void renderizarTablaRanking() {
        List<LineaOrdenDeMeritoDTO> lineas = orden.getLineasRanking();

        // Aprobados
        configurarRanking(colApPosicion, colApTipoDoc, colApNroDoc, colApApellido, colApNombre, colApPuntaje,
                colApFechaInicio, colApFechaFin, colApAccesos);
        tblAprobados.getItems().setAll(filtrar(lineas, l -> "APROBADO".equals(l.getEstadoFinal())));

        // No Aprobados
        configurarRanking(colNoApPosicion, colNoApTipoDoc, colNoApNroDoc, colNoApApellido, colNoApNombre,
                colNoApPuntaje, colNoApFechaInicio, colNoApFechaFin, colNoApAccesos);
        tblNoAprobados.getItems().setAll(filtrar(lineas, l -> "NO_APROBADO".equals(l.getEstadoFinal())));

        // Resto (estado distinto de COMPLETO)
        colResEstado.setCellValueFactory(c -> texto(c.getValue().getEstadoFinal().substring(0, 1)));
        colResTipoDoc.setCellValueFactory(c -> texto(c.getValue().getTipoDocumento()));
        colResNroDoc.setCellValueFactory(c -> texto(c.getValue().getNroDocumento()));
        colResApellido.setCellValueFactory(c -> texto(c.getValue().getApellidoCandidato()));
        colResNombre.setCellValueFactory(c -> texto(c.getValue().getNombreCandidato()));
        colResFechaInicio.setCellValueFactory(c -> texto(fecha(c.getValue().getFechaInicio())));
        colResUltimoIngreso.setCellValueFactory(c -> texto(fecha(c.getValue().getFechaUltimoIngreso())));
        colResAccesos.setCellValueFactory(c -> texto(String.valueOf(c.getValue().getAccesos())));
        tblResto.getItems().setAll(filtrar(lineas, l -> !"APROBADO".equals(l.getEstadoFinal())
                && !"NO_APROBADO".equals(l.getEstadoFinal())));
    }

    @SafeVarargs
    private void configurarRanking(TableColumn<LineaOrdenDeMeritoDTO, String>... c) {
        c[0].setCellValueFactory(f -> texto(String.valueOf(f.getValue().getPosicionRanking())));
        c[1].setCellValueFactory(f -> texto(f.getValue().getTipoDocumento()));
        c[2].setCellValueFactory(f -> texto(f.getValue().getNroDocumento()));
        c[3].setCellValueFactory(f -> texto(f.getValue().getApellidoCandidato()));
        c[4].setCellValueFactory(f -> texto(f.getValue().getNombreCandidato()));
        c[5].setCellValueFactory(f -> texto(String.format(Locale.forLanguageTag("es-AR"), "%.2f", f.getValue().getPuntajeFinal())));
        c[6].setCellValueFactory(f -> texto(fecha(f.getValue().getFechaInicio())));
        c[7].setCellValueFactory(f -> texto(fecha(f.getValue().getFechaFin())));
        c[8].setCellValueFactory(f -> texto(String.valueOf(f.getValue().getAccesos())));
    }

    private List<LineaOrdenDeMeritoDTO> filtrar(List<LineaOrdenDeMeritoDTO> lineas, Predicate<LineaOrdenDeMeritoDTO> filtro) {
        return lineas.stream().filter(filtro).toList();
    }

    private SimpleStringProperty texto(String valor) {
        return new SimpleStringProperty(valor == null ? "" : valor);
    }

    private String fecha(LocalDate fecha) {
        return fecha == null ? "-" : fecha.format(FECHA);
    }

    @FXML
    public void escucharClickImprimir() {
        try {
            gestorDeOrdenDeMerito.imprimirOrdenDeMerito(orden);
            Alert alerta = new Alert(Alert.AlertType.INFORMATION);
            alerta.setTitle("Orden de Mérito");
            alerta.setHeaderText(null);
            alerta.setContentText("El orden de mérito para el puesto " + orden.getNombrePuesto()
                    + " ha sido impreso correctamente.");
            alerta.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("Error");
            alerta.setHeaderText(null);
            alerta.setContentText("No se pudo imprimir el orden de mérito.");
            alerta.showAndWait();
        }
    }

    @FXML
    public void escucharClickCancelar() {
        try {
            navegador.abrirEnMismaVentana("/fxml/PantallaOrdenDeMerito.fxml", "Capital Humano - Orden de Mérito", btnCancelar);
        } catch (Exception e) {
            e.printStackTrace();
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("Error");
            alerta.setHeaderText(null);
            alerta.setContentText("No se pudo volver a la búsqueda de puestos.");
            alerta.showAndWait();
        }
    }
}
