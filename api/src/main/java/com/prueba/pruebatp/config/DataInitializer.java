package com.prueba.pruebatp.config;

import com.prueba.pruebatp.DAO.IUsuarioDAO;
import com.prueba.pruebatp.domain.Candidato;
import com.prueba.pruebatp.domain.Consultor;
import com.prueba.pruebatp.domain.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/**
 * Datos iniciales de la aplicación.
 * Solo inserta lo que no existe,
 * por lo que se puede ejecutar en cada arranque sin duplicar datos.
 * Se desactiva con app.seed.enabled=false.
 *
 * Carga usuarios (ADMIN, SISTEMA y candidatos de prueba).
 * El catálogo (configuración, puestos, competencias, factores, preguntas) lo carga CatalogoInitializer.
 */
@Component
@Order(1)
@ConditionalOnProperty(
        name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final IUsuarioDAO usuarioDAO;

    @Autowired
    public DataInitializer(IUsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    @Override
    public void run(String... args) {
        sembrarConsultor("ADMIN", "Administrador", "Capital Humano", "DNI", "30000001", 1);
	sembrarConsultor("MGARCIA", "Marta", "García", "DNI", "28111222", 2);
	sembrarConsultor("RPEREZ", "Roberto", "Pérez", "DNI", "31222333", 3);
        sembrarSistema();
        sembrarCandidato("Juan", "Pérez", "20111222", 'M', 1001);
        sembrarCandidato("María", "Gómez", "27333444", 'F', 1002);
        sembrarCandidato("Lucas", "Fernández", "34555666", 'M', 1003);
        sembrarCandidato("Sofía", "Rodríguez", "38777888", 'F', 1004);
        sembrarCandidato("Martín", "López", "40999000", 'M', 1005);
        sembrarCandidato("Valentina", "Castro", "36111222", 'F', 1006);
        sembrarCandidato("Nicolás", "Benítez", "33222333", 'M', 1007);
        sembrarCandidato("Camila", "Acosta", "39444555", 'F', 1008);
        sembrarCandidato("Federico", "Molina", "31666777", 'M', 1009);
        sembrarCandidato("Agustina", "Herrera", "41888999", 'F', 1010);
        sembrarCandidato("Diego", "Sosa", "29123456", 'M', 1011);
        sembrarCandidato("Florencia", "Ríos", "37234567", 'F', 1012);
        sembrarCandidato("Matías", "Romero", "35345678", 'M', 1013);
        sembrarCandidato("Lucía", "Álvarez", "42456789", 'F', 1014);
        sembrarCandidato("Tomás", "Giménez", "32567890", 'M', 1015);
        sembrarCandidato("Julieta", "Medina", "38678901", 'F', 1016);
        sembrarCandidato("Santiago", "Ruiz", "30789012", 'M', 1017);
        sembrarCandidato("Carolina", "Díaz", "34890123", 'F', 1018);
        sembrarCandidato("Gonzalo", "Torres", "43901234", 'M', 1019, false); // candidato dado de baja
        sembrarCandidato("Ana", "Pérez", "36012345", 'F', 1020);             // mismo apellido que Juan Pérez
        sembrarCandidato("María Belén", "Gómez", "37123123", 'F', 1021);     // mismo apellido que María Gómez
    }

    private void sembrarConsultor(String nombreUsuario, String nombre, String apellido,
                                  String tipoDoc, String nroDoc, int legajo) {
        if (usuarioDAO.buscarPorNombreUsuario(nombreUsuario).isPresent()) return;

        Usuario u = nuevoUsuario(nombreUsuario, nombre, apellido, tipoDoc, nroDoc, 'M');
        Consultor c = new Consultor();
        c.setLegajoConsultor(legajo);
        c.setFechaAsignacion(LocalDate.now());
        c.setEstaActivo(true);
        c.setUsuario(u);
        u.getRoles().add(c);
        usuarioDAO.save(u);
    }

    private void sembrarSistema() {
        if (usuarioDAO.buscarPorNombreUsuario("SISTEMA").isPresent()) return;
        usuarioDAO.save(nuevoUsuario("SISTEMA", "Sistema", "Automático", "SIS", "0", 'M'));
    }

    private void sembrarCandidato(String nombre, String apellido, String nroDoc, char genero, int legajo) {
        sembrarCandidato(nombre, apellido, nroDoc, genero, legajo, true);
    }

    private void sembrarCandidato(String nombre, String apellido, String nroDoc, char genero, int legajo,
                                  boolean activo) {
        if (usuarioDAO.buscarPorDocumento("DNI", nroDoc).isPresent()) return;

        Usuario u = nuevoUsuario(null, nombre, apellido, "DNI", nroDoc, genero);
        Candidato c = new Candidato();
        c.setLegajoCandidato(legajo);
        c.setFechaAsignacion(LocalDate.now());
        c.setEstaActivo(activo);
        c.setUsuario(u);
        u.getRoles().add(c);
        usuarioDAO.save(u);
    }

    private Usuario nuevoUsuario(String nombreUsuario, String nombre, String apellido,
                                 String tipoDoc, String nroDoc, char genero) {
        Usuario u = new Usuario();
        u.setNombreUsuario(nombreUsuario);
        u.setNombre(nombre);
        u.setApellido(apellido);
        u.setTipoDocumento(tipoDoc);
        u.setNroDocumento(nroDoc);
        u.setFechaNacimiento(Date.from(LocalDate.of(1990, 1, 1).atStartOfDay(ZoneId.systemDefault()).toInstant()));
        u.setGenero(genero);
        u.setNacionalidad("Argentina");
        u.setEmail(nombreUsuario != null
                ? nombreUsuario.toLowerCase() + "@capitalhumano.local"
                : sinAcentos(nombre).toLowerCase().replace(" ", "") + "." + nroDoc + "@demo.local");
        return u;
    }

    private String sinAcentos(String texto) {
        return java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
