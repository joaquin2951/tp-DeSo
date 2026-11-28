package com.prueba.pruebatp.boundary;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TitledPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.Locale;

public final class ReglasDeEntrada {

    private static final String CLAVE_ENTER = "reglasDeEntrada.enter";

    private ReglasDeEntrada() {
    }

    /** Aplica las reglas a todos los campos de texto de la pantalla y a la escena (tecla Enter) */
    public static void aplicar(Scene escena) {
        if (escena == null) return;
        if (escena.getRoot() != null) {
            aplicarMayusculas(escena.getRoot());
        }
        if (!escena.getProperties().containsKey(CLAVE_ENTER)) {
            escena.getProperties().put(CLAVE_ENTER, Boolean.TRUE);
            escena.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                if (e.getCode() == KeyCode.ENTER && escena.getFocusOwner() instanceof ButtonBase boton
                        && !boton.isDisabled()) {
                    boton.fire();
                    e.consume();
                }
            });
        }
    }

    /** Convierte a mayúsculas todos los campos de texto (salvo contraseñas) que no tengan ya un formateador */
    public static void aplicarMayusculas(Node nodo) {
        if (nodo == null) return;

        if (nodo instanceof TextInputControl campo) {
            if (!(campo instanceof PasswordField) && campo.getTextFormatter() == null) {
                campo.setTextFormatter(new TextFormatter<String>(cambio -> filtrar(cambio, true, 0)));
            }
            return;
        }
        if (nodo instanceof ComboBox<?> combo && combo.isEditable()) {
            aplicarMayusculas(combo.getEditor());
        }

        // contenedores cuyo contenido no aparece entre los hijos hasta que se dibujan
        if (nodo instanceof ScrollPane scroll) {
            aplicarMayusculas(scroll.getContent());
        } else if (nodo instanceof TitledPane titulado) {
            aplicarMayusculas(titulado.getContent());
        } else if (nodo instanceof TabPane pestanias) {
            for (Tab tab : pestanias.getTabs()) aplicarMayusculas(tab.getContent());
        } else if (nodo instanceof SplitPane division) {
            for (Node item : division.getItems()) aplicarMayusculas(item);
        }

        if (nodo instanceof Parent padre) {
            for (Node hijo : padre.getChildrenUnmodifiable()) aplicarMayusculas(hijo);
        }
    }

    /** Campo en mayúsculas y con longitud máxima (0 = sin límite) */
    public static void mayusculasConLimite(TextInputControl campo, int maximo) {
        campo.setTextFormatter(new TextFormatter<String>(cambio -> filtrar(cambio, true, maximo)));
    }

    /** Solo longitud máxima (para contraseñas y claves, que respetan mayúsculas y minúsculas) */
    public static void limitarLongitud(TextInputControl campo, int maximo) {
        campo.setTextFormatter(new TextFormatter<String>(cambio -> filtrar(cambio, false, maximo)));
    }

    private static TextFormatter.Change filtrar(TextFormatter.Change cambio, boolean mayusculas, int maximo) {
        if (mayusculas && cambio.isContentChange()) {
            cambio.setText(cambio.getText().toUpperCase(Locale.ROOT));
        }
        if (maximo > 0 && cambio.getControlNewText().length() > maximo) {
            return null; // se rechaza el cambio que supera la longitud máxima
        }
        return cambio;
    }
}
