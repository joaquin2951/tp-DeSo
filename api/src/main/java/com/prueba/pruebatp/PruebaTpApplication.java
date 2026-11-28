package com.prueba.pruebatp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class PruebaTpApplication extends Application {
    ConfigurableApplicationContext context;
    @Override
    public void start(Stage stage) throws Exception{
        context = SpringApplication.run(PruebaTpApplication.class);

        //cargo mi primera pantalla FXML
        // Prepara el cargador FXML
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/PantallaAutenticacionUsuario.fxml"));

        // Permite que Spring inyecte dependencias (@Autowired) dentro de los controladores FXML
        fxmlLoader.setControllerFactory(context::getBean);

        // Carga la vista
        Parent root = fxmlLoader.load();
        javafx.geometry.Rectangle2D pantalla = javafx.stage.Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(root, pantalla.getWidth(), pantalla.getHeight());
        // mayúsculas en los campos de texto y Enter = clic sobre un botón (requerimientos especiales de los CU)
        com.prueba.pruebatp.boundary.ReglasDeEntrada.aplicar(scene);

        stage.setTitle("Sistema de Evaluación de Candidatos");
        stage.setScene(scene);
        stage.setMaximized(true); // todas las ventanas se abren maximizadas
        stage.show();
    }

    @Override
    public void stop() {
        // Cierra el contexto de Spring al cerrar la ventana de JavaFX
        context.close();
    }

    public static void main(String[] args) {
        launch(args);
    }

}

