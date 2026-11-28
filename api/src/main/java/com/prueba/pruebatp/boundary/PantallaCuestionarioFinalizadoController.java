package com.prueba.pruebatp.boundary;

import com.prueba.pruebatp.DTO.sesion.SesionActual;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.ResourceBundle;

/** pop-up de finalización del cuestionario */
@Component
@Scope("prototype")
public class PantallaCuestionarioFinalizadoController implements Initializable {

    @FXML private Label lblAvatar;
    @FXML private Button btnAceptar;

    @Autowired
    private SesionActual sesionActual;
    @Autowired
    private NavegadorPantallas navegador;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblAvatar.setText(sesionActual.getInicialesCandidato());
    }

    @FXML
    public void escucharClickAceptar() {
        PantallaCuestionarioInstruccionesController.volverAlIngreso(navegador, sesionActual, btnAceptar);
    }
}
