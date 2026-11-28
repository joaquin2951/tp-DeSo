package com.prueba.pruebatp.boundary;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.function.Consumer;

@Component
public class NavegadorPantallas {

    private final ConfigurableApplicationContext springContext;

    @Autowired
    public NavegadorPantallas(ConfigurableApplicationContext springContext) {
        this.springContext = springContext;
    }

    private FXMLLoader prepararCarga(String fxml) {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
        loader.setControllerFactory(springContext::getBean);
        return loader;
    }

    /** Reemplaza el contenido de la ventana donde está el nodo "origen". */
    public void abrirEnMismaVentana(String fxml, String titulo, Node origen) throws IOException {
        abrirEnMismaVentana(fxml, titulo, origen, controlador -> { });
    }

    /**
     * Antes de mostrar la pantalla le da a su controlador la oportunidad
     * de inicializarse con datos (inicializar(candidatos)).
     */
    public <T> void abrirEnMismaVentana(String fxml, String titulo, Node origen, Consumer<T> inicializador)
            throws IOException {
        FXMLLoader loader = prepararCarga(fxml);
        Parent raiz = loader.load();
        T controlador = loader.getController();
        inicializador.accept(controlador);

        // Cambiamos solo la raíz de la escena (no la escena entera): así la ventana conserva su tamaño
        // Hicimos esto porque teniamos el problema de que se achicaba al navegar de una pantalla a otra.
        Scene escena = origen.getScene();
        Stage stage = (Stage) escena.getWindow();
        escena.setRoot(raiz);
        ReglasDeEntrada.aplicar(escena); // mayúsculas y tecla Enter
        stage.setTitle(titulo);
        stage.setMaximized(true);
    }

    /** Abre una ventana nueva y cierra la ventana donde está el nodo "origen". */
    public void abrirEnNuevaVentana(String fxml, String titulo, Node origen) throws IOException {
        Parent raiz = prepararCarga(fxml).load();
        Rectangle2D pantalla = Screen.getPrimary().getVisualBounds();
        Stage nueva = new Stage();
        nueva.setTitle(titulo);
        nueva.setScene(new Scene(raiz, pantalla.getWidth(), pantalla.getHeight()));
        ReglasDeEntrada.aplicar(nueva.getScene());
        nueva.setMaximized(true);
        nueva.show();
        origen.getScene().getWindow().hide();
    }

    /**
     * Abre una pantalla como ventana modal sobre la ventana del nodo "origen" y espera a que se cierre.
     * Antes de mostrarla le da al controlador de la pantalla la oportunidad de inicializarse
     * (inicializar(modo, datos)).
     */
    public <T> void abrirModal(String fxml, String titulo, Node origen, Consumer<T> inicializador) throws IOException {
        FXMLLoader loader = prepararCarga(fxml);
        Parent raiz = loader.load();
        T controlador = loader.getController();
        inicializador.accept(controlador);

        // El modal ocupa el mismo lugar y tamaño que la ventana desde la que se abre
        javafx.stage.Window duenio = origen.getScene().getWindow();
        Stage modal = new Stage();
        modal.initOwner(duenio);
        modal.initModality(Modality.WINDOW_MODAL);
        modal.setTitle(titulo);
        modal.setScene(new Scene(raiz, duenio.getWidth(), duenio.getHeight()));
        ReglasDeEntrada.aplicar(modal.getScene());
        modal.setX(duenio.getX());
        modal.setY(duenio.getY());
        modal.setMaximized(true);
        modal.showAndWait();
    }

    /**
     * Abre un diálogo modal chico con su tamaño natural, centrado sobre la ventana del nodo "origen"
     * Espera a que se cierre.
     */
    public <T> void abrirDialogo(String fxml, String titulo, Node origen, Consumer<T> inicializador) throws IOException {
        FXMLLoader loader = prepararCarga(fxml);
        Parent raiz = loader.load();
        T controlador = loader.getController();
        inicializador.accept(controlador);

        javafx.stage.Window duenio = origen.getScene().getWindow();
        Stage dialogo = new Stage();
        dialogo.initOwner(duenio);
        dialogo.initModality(Modality.WINDOW_MODAL);
        dialogo.setTitle(titulo);
        dialogo.setScene(new Scene(raiz));
        ReglasDeEntrada.aplicar(dialogo.getScene());
        dialogo.setResizable(false);
        dialogo.setOnShown(e -> {
            dialogo.setX(duenio.getX() + (duenio.getWidth() - dialogo.getWidth()) / 2);
            dialogo.setY(duenio.getY() + (duenio.getHeight() - dialogo.getHeight()) / 2);
        });
        dialogo.showAndWait();
    }
}
