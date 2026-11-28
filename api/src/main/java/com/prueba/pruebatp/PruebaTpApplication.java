package com.prueba.pruebatp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la API REST de Capit@l Humano.
 * <p>
 * Levanta el servidor web embebido (por defecto en el puerto 8080). La interfaz de usuario es el frontend
 * en Next.js de la carpeta {@code /frontend}, que consume esta API.
 */
@SpringBootApplication
public class PruebaTpApplication {

    public static void main(String[] args) {
        SpringApplication.run(PruebaTpApplication.class, args);
    }
}
