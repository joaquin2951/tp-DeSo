package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICandidatoDAO;
import com.prueba.pruebatp.DAO.IUsuarioDAO;
import com.prueba.pruebatp.DTO.ResultadoImportacionDTO;
import com.prueba.pruebatp.domain.Candidato;
import com.prueba.pruebatp.domain.Usuario;
import com.prueba.pruebatp.exception.ArchivoInvalidoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.DoubleConsumer;

@Service
public class GestorDeCandidatos {

    private static final String SEPARADOR = ";";
    private static final int CANTIDAD_COLUMNAS = 11;
    private static final Set<String> TIPOS_DOCUMENTO = Set.of("DNI", "LE", "LC", "PP");
    private static final String COLUMNAS_ESPERADAS = "Nro candidato; Apellido; Nombre; Nro documento; "
            + "Tipo documento; Fecha de nacimiento; Género; Nacionalidad; Email; Escolaridad; Eliminado";

    private final ICandidatoDAO candidatoDAO;
    private final IUsuarioDAO usuarioDAO;
    private final GestorDeAuditoria gestorDeAuditoria;

    @Autowired
    public GestorDeCandidatos(ICandidatoDAO candidatoDAO, IUsuarioDAO usuarioDAO, GestorDeAuditoria gestorDeAuditoria) {
        this.candidatoDAO = candidatoDAO;
        this.usuarioDAO = usuarioDAO;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    @Transactional(readOnly = true)
    /** @throws RecursoNoEncontradoException si no existe un candidato con ese legajo */
    public Candidato obtenerCandidato(int legajo) {
        return candidatoDAO.buscarPorLegajo(legajo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el candidato " + legajo));
    }

    /** Los filtros vacíos ("") no filtran */
    @Transactional(readOnly = true)
    public List<Candidato> buscarCandidatos(String nombre, String apellido, String nroCandidato) {
        return candidatoDAO.buscarPorFiltros(nombre, apellido, nroCandidato);
    }


    //importar candidatos
    /**
     * Importa el archivo CSV del sistema de gestión de candidatos y CV. La clave de cada fila es el Nro candidato:
     * si no existe se crea, si existe se actualiza y si la columna Eliminado es True se da de baja (baja lógica).
     * Las filas con errores se informan y no se importan; el resto sí. Hacemos todo en una sola transaccion.
     *
     * @param progreso recibe el avance entre 0 y 1, para la barra de progreso de la pantalla
     * @throws ArchivoInvalidoException si el archivo no se puede leer o no tiene el formato esperado
     */
    @Transactional
    public ResultadoImportacionDTO importarCandidatos(byte[] contenido, int idUsuario) {
        List<String> lineas = obtenerLineas(contenido);

        // la primera fila con contenido es el encabezado con los nombres de las columnas
        int indiceEncabezado = 0;
        while (indiceEncabezado < lineas.size() && lineas.get(indiceEncabezado).isBlank()) indiceEncabezado++;
        if (indiceEncabezado == lineas.size()) {
            throw new ArchivoInvalidoException("El archivo está vacío.");
        }
        if (lineas.get(indiceEncabezado).split(SEPARADOR, -1).length != CANTIDAD_COLUMNAS) {
            throw new ArchivoInvalidoException("El archivo no tiene el formato esperado. La primera fila debe tener "
                    + "los nombres de las " + CANTIDAD_COLUMNAS + " columnas separadas por punto y coma:\n"
                    + COLUMNAS_ESPERADAS);
        }

        ResultadoImportacionDTO resultado = new ResultadoImportacionDTO();
        for (int i = indiceEncabezado + 1; i < lineas.size(); i++) {
            String linea = lineas.get(i);
            if (!linea.isBlank()) {
                try {
                    importarFila(FilaCandidato.desde(linea), idUsuario, resultado);
                } catch (IllegalArgumentException | ValidacionNegocioException e) {
                    // Error de una fila: se informa en el resultado y se sigue con las demás.
                    // IllegalArgumentException: formato de la fila (FilaCandidato.desde).
                    // ValidacionNegocioException: regla de negocio (documento de otra persona, en importarFila).
                    resultado.getErrores().add("Fila " + (i + 1) + ": " + e.getMessage());
                }
            }
        }
        return resultado;
    }

    private void importarFila(FilaCandidato fila, int idUsuario, ResultadoImportacionDTO resultado) {
        Optional<Candidato> existente = candidatoDAO.buscarPorLegajo(fila.nroCandidato);

        if (fila.eliminado) {
            if (existente.isPresent() && existente.get().isEstaActivo()) {
                existente.get().setEstaActivo(false);
                candidatoDAO.modificar(existente.get());
                gestorDeAuditoria.registrar(idUsuario, "BAJA", "Candidato", existente.get().getIdRol());
                resultado.setEliminados(resultado.getEliminados() + 1);
            } else {
                resultado.setSinCambios(resultado.getSinCambios() + 1); // no existe o ya estaba dado de baja
            }
            return;
        }

        // el documento no puede pertenecer a otra persona (otro candidato o un consultor)
        Optional<Usuario> duenioDocumento = usuarioDAO.buscarPorDocumento(fila.tipoDocumento, fila.nroDocumento);
        if (duenioDocumento.isPresent() && (existente.isEmpty()
                || duenioDocumento.get().getIdUsuario() != existente.get().getUsuario().getIdUsuario())) {
            throw new ValidacionNegocioException("el documento " + fila.tipoDocumento + " " + fila.nroDocumento
                    + " ya pertenece a otra persona registrada en el sistema");
        }

        if (existente.isEmpty()) {
            Usuario usuario = new Usuario();
            fila.copiarEn(usuario);
            Candidato candidato = new Candidato();
            candidato.setLegajoCandidato(fila.nroCandidato);
            candidato.setFechaAsignacion(LocalDate.now());
            candidato.setEstaActivo(true);
            candidato.setUsuario(usuario);
            usuario.getRoles().add(candidato);
            usuarioDAO.save(usuario); // guarda también el candidato
            gestorDeAuditoria.registrar(idUsuario, "ALTA", "Candidato", candidato.getIdRol());
            resultado.setCreados(resultado.getCreados() + 1);
            return;
        }

        Candidato candidato = existente.get();
        Usuario usuario = candidato.getUsuario();
        if (fila.coincideCon(usuario) && candidato.isEstaActivo()) {
            resultado.setSinCambios(resultado.getSinCambios() + 1);
            return;
        }
        fila.copiarEn(usuario);
        candidato.setEstaActivo(true); // si estaba dado de baja y vuelve a venir, se reactiva
        candidatoDAO.modificar(candidato);
        gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "Candidato", candidato.getIdRol());
        resultado.setActualizados(resultado.getActualizados() + 1);
    }

    // Es lo mismo que leerLineas, pero recibe los bytes del archivo en lugar de la ruta. Se usa para el endpoint de importación.
    // Lo agregué como método nuevo en lugar de modificar leerLineas por si alguien lo estaba usando en otro lado y no quería que se rompa.
    private List<String> obtenerLineas(byte[] bytes) {
        String texto;
        try {
            texto = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            texto = new String(bytes, Charset.forName("windows-1252"));
        }
        if (texto.startsWith("﻿")) {
            texto = texto.substring(1);
        }
        return texto.lines().toList();
    }

    private List<String> leerLineas(String rutaArchivo) {
        if (rutaArchivo == null || rutaArchivo.isBlank()) {
            throw new ArchivoInvalidoException("Debe seleccionar el archivo CSV a importar.");
        }
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(Path.of(rutaArchivo));
        } catch (IOException e) {
            throw new ArchivoInvalidoException("No se pudo leer el archivo " + rutaArchivo + ".");
        }
        String texto;
        try {
            texto = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            texto = new String(bytes, Charset.forName("windows-1252"));
        }
        if (texto.startsWith("﻿")) {
            texto = texto.substring(1);
        }
        return texto.lines().toList();
    }

    /** Una fila del CSV, ya validada. */
    private static final class FilaCandidato {
        int nroCandidato;
        String apellido;
        String nombre;
        String nroDocumento;
        String tipoDocumento;
        LocalDate fechaNacimiento;
        char genero;
        String nacionalidad;
        String email;
        String escolaridad;
        boolean eliminado;

        static FilaCandidato desde(String linea) {
            String[] c = linea.split(SEPARADOR, -1);
            if (c.length != CANTIDAD_COLUMNAS) {
                throw new IllegalArgumentException("tiene " + c.length + " columnas y se esperaban "
                        + CANTIDAD_COLUMNAS);
            }
            for (int i = 0; i < c.length; i++) {
                c[i] = sinComillas(c[i].trim());
            }

            FilaCandidato f = new FilaCandidato();
            try {
                f.nroCandidato = Integer.parseInt(c[0]);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("el Nro candidato \"" + c[0] + "\" no es un número");
            }
            if (f.nroCandidato <= 0) {
                throw new IllegalArgumentException("el Nro candidato debe ser mayor que cero");
            }

            f.eliminado = switch (c[10].toUpperCase()) {
                case "TRUE" -> true;
                case "FALSE" -> false;
                default -> throw new IllegalArgumentException("la columna Eliminado debe ser True o False");
            };
            if (f.eliminado) {
                return f; // para dar de baja alcanza con el Nro candidato
            }

            f.apellido = obligatorio(c[1], "Apellido");
            f.nombre = obligatorio(c[2], "Nombre");
            f.nroDocumento = obligatorio(c[3], "Nro documento");
            f.tipoDocumento = obligatorio(c[4], "Tipo documento").toUpperCase();
            if (!TIPOS_DOCUMENTO.contains(f.tipoDocumento)) {
                throw new IllegalArgumentException("el Tipo documento debe ser DNI, LE, LC o PP");
            }
            try {
                f.fechaNacimiento = LocalDate.parse(obligatorio(c[5], "Fecha de nacimiento")); // aaaa-mm-dd
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("la Fecha de nacimiento debe tener el formato aaaa-mm-dd");
            }
            if (f.fechaNacimiento.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("la Fecha de nacimiento no puede ser futura");
            }
            String genero = obligatorio(c[6], "Género").toUpperCase();
            if (!genero.equals("H") && !genero.equals("M")) {
                throw new IllegalArgumentException("el Género debe ser H o M");
            }
            f.genero = genero.charAt(0);
            f.nacionalidad = vacioANulo(c[7]);
            f.email = vacioANulo(c[8]);
            if (f.email != null && !f.email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                throw new IllegalArgumentException("el Email \"" + f.email + "\" no es válido");
            }
            f.escolaridad = vacioANulo(c[9]);
            return f;
        }

        void copiarEn(Usuario u) {
            u.setApellido(apellido);
            u.setNombre(nombre);
            u.setNroDocumento(nroDocumento);
            u.setTipoDocumento(tipoDocumento);
            u.setFechaNacimiento(Date.from(fechaNacimiento.atStartOfDay(ZoneId.systemDefault()).toInstant()));
            u.setGenero(genero);
            u.setNacionalidad(nacionalidad);
            u.setEmail(email);
            u.setEscolaridad(escolaridad);
        }

        boolean coincideCon(Usuario u) {
            LocalDate nacimiento = u.getFechaNacimiento() == null ? null
                    : Instant.ofEpochMilli(u.getFechaNacimiento().getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
            return Objects.equals(apellido, u.getApellido()) && Objects.equals(nombre, u.getNombre())
                    && Objects.equals(nroDocumento, u.getNroDocumento())
                    && Objects.equals(tipoDocumento, u.getTipoDocumento())
                    && Objects.equals(fechaNacimiento, nacimiento) && genero == u.getGenero()
                    && Objects.equals(nacionalidad, u.getNacionalidad()) && Objects.equals(email, u.getEmail())
                    && Objects.equals(escolaridad, u.getEscolaridad());
        }

        private static String obligatorio(String valor, String columna) {
            if (valor.isEmpty()) {
                throw new IllegalArgumentException("falta el dato de la columna " + columna);
            }
            return valor;
        }

        private static String vacioANulo(String valor) {
            return valor.isEmpty() ? null : valor;
        }

        private static String sinComillas(String valor) {
            return valor.length() >= 2 && valor.startsWith("\"") && valor.endsWith("\"")
                    ? valor.substring(1, valor.length() - 1).trim() : valor;
        }
    }
}
