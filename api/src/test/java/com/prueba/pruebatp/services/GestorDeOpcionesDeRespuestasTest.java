package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IOpcionDeRespuestaDAO;
import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDeRespuestaDTO;
import com.prueba.pruebatp.domain.ItemOpcion;
import com.prueba.pruebatp.domain.OpcionDeRespuesta;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.EntidadEnUsoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de {@link GestorOpcionesDeRespuestas}
 */
@ExtendWith(MockitoExtension.class)
public class GestorDeOpcionesDeRespuestasTest {

    private static final int ID_USUARIO = 7;
    private static final int ID_OPCION = 1;

    @Mock
    private IOpcionDeRespuestaDAO opcionDeRespuestaDAO;

    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorOpcionesDeRespuestas gestor;

    @Nested
    @DisplayName("altaOpcion")
    class AltaOpcion {

        @Test
        @DisplayName("con datos válidos guarda la opción con los ítems en orden 1, 2, 3 y la audita")
        void datosValidos() {
            when(opcionDeRespuestaDAO.existeNombre("Frecuencia")).thenReturn(false);

            OpcionDeRespuestaDTO resultado = gestor.altaOpcion("Frecuencia", "Qué tan seguido",
                    List.of(itemNuevo("Siempre"), itemNuevo("A veces"), itemNuevo("Nunca")), ID_USUARIO);

            ArgumentCaptor<OpcionDeRespuesta> guardada = ArgumentCaptor.forClass(OpcionDeRespuesta.class);
            verify(opcionDeRespuestaDAO).guardar(guardada.capture());
            assertThat(guardada.getValue().getItems())
                    .extracting(ItemOpcion::getOrdenVisualizacion)
                    .containsExactly(1, 2, 3);
            verify(gestorDeAuditoria).registrar(eq(ID_USUARIO), eq("ALTA"), eq("OpcionDeRespuesta"), anyInt());

            assertThat(resultado.getNombre()).isEqualTo("Frecuencia");
            assertThat(resultado.getDescripcion()).isEqualTo("Qué tan seguido");
            assertThat(resultado.getItems())
                    .extracting(ItemOpcionDTO::getDescripcion)
                    .containsExactly("Siempre", "A veces", "Nunca");
        }

        @ParameterizedTest(name = "items = {0}")
        @NullAndEmptySource
        @DisplayName("sin ítems falla sin tocar la base")
        void sinItems(List<ItemOpcionDTO> items) {
            assertThatThrownBy(() -> gestor.altaOpcion("Frecuencia", null, items, ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("Una opción de respuesta necesita al menos 2 ítems");
            verifyNoInteractions(opcionDeRespuestaDAO, gestorDeAuditoria);
        }

        @Test
        @DisplayName("con un solo ítem falla")
        void unSoloItem() {
            assertThatThrownBy(() -> gestor.altaOpcion("Frecuencia", null, List.of(itemNuevo("Siempre")), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("Una opción de respuesta necesita al menos 2 ítems");
            verifyNoInteractions(opcionDeRespuestaDAO, gestorDeAuditoria);
        }

        @ParameterizedTest(name = "descripción = \"{0}\"")
        @ValueSource(strings = {"", "   "})
        @DisplayName("con un ítem sin descripción falla")
        void itemSinDescripcion(String descripcion) {
            assertThatThrownBy(() -> gestor.altaOpcion("Frecuencia", null,
                    List.of(itemNuevo("Siempre"), itemNuevo(descripcion)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("Todos los ítems deben tener descripción");
            verifyNoInteractions(opcionDeRespuestaDAO, gestorDeAuditoria);
        }

        @Test
        @DisplayName("con un ítem de descripción null falla")
        void itemDescripcionNull() {
            assertThatThrownBy(() -> gestor.altaOpcion("Frecuencia", null,
                    List.of(itemNuevo("Siempre"), itemNuevo(null)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("Todos los ítems deben tener descripción");
        }

        @Test
        @DisplayName("con ítems repetidos (sin importar mayúsculas ni espacios) falla")
        void itemsRepetidos() {
            assertThatThrownBy(() -> gestor.altaOpcion("Frecuencia", null,
                    List.of(itemNuevo("Siempre"), itemNuevo("  siempre ")), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("La descripción del ítem ('siempre') está repetida");
            verifyNoInteractions(opcionDeRespuestaDAO, gestorDeAuditoria);
        }

        @Test
        @DisplayName("si ya existe una opción con ese nombre lanza DatoDuplicadoException")
        void nombreDuplicado() {
            when(opcionDeRespuestaDAO.existeNombre("Frecuencia")).thenReturn(true);

            assertThatThrownBy(() -> gestor.altaOpcion("Frecuencia", null,
                    List.of(itemNuevo("Siempre"), itemNuevo("Nunca")), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class)
                    .hasMessage("Ya existe una opción de respuesta con ese nombre.");
            verify(opcionDeRespuestaDAO, never()).guardar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }
    }

    @Nested
    @DisplayName("modificarOpcion")
    class ModificarOpcion {

        @Test
        @DisplayName("si no existe lanza RecursoNoEncontradoException")
        void noExiste() {
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.modificarOpcion(ID_OPCION, null,
                    List.of(item(10, "Sí"), item(11, "No")), ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("No existe la opción de respuesta 1");
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si está dada de baja lanza RecursoNoEncontradoException")
        void dadaDeBaja() {
            OpcionDeRespuesta opcion = opcionSiNo();
            opcion.setEstaActiva(false);
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcion));

            assertThatThrownBy(() -> gestor.modificarOpcion(ID_OPCION, null,
                    List.of(item(10, "Sí"), item(11, "No")), ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("La opción de respuesta 1 está dada de baja");
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si se agrega un ítem falla")
        void agregaItem() {
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcionSiNo()));

            assertThatThrownBy(() -> gestor.modificarOpcion(ID_OPCION, null,
                    List.of(item(10, "Sí"), item(11, "No"), item(0, "Tal vez")), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("En la modificación no se pueden agregar ni quitar ítems");
            verify(opcionDeRespuestaDAO, never()).modificar(any());
        }

        @Test
        @DisplayName("si se cambia un ítem por otro distinto falla")
        void cambiaItem() {
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcionSiNo()));

            assertThatThrownBy(() -> gestor.modificarOpcion(ID_OPCION, null,
                    List.of(item(10, "Sí"), item(99, "No")), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("En la modificación no se pueden agregar ni quitar ítems");
            verify(opcionDeRespuestaDAO, never()).modificar(any());
        }

        @Test
        @DisplayName("si la usan preguntas y se reordenan los ítems lanza EntidadEnUsoException")
        void enUsoYReordena() {
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcionSiNo()));
            when(opcionDeRespuestaDAO.estaEnUso(ID_OPCION)).thenReturn(true);

            assertThatThrownBy(() -> gestor.modificarOpcion(ID_OPCION, null,
                    List.of(item(11, "No"), item(10, "Sí")), ID_USUARIO))
                    .isInstanceOf(EntidadEnUsoException.class)
                    .hasMessage("La opción de respuesta está siendo usada por preguntas: "
                            + "no se pueden reordenar sus ítems.");
            verify(opcionDeRespuestaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si la usan preguntas igual se pueden cambiar las descripciones sin reordenar")
        void enUsoCambiaDescripciones() {
            OpcionDeRespuesta opcion = opcionSiNo();
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcion));
            when(opcionDeRespuestaDAO.estaEnUso(ID_OPCION)).thenReturn(true);

            OpcionDeRespuestaDTO resultado = gestor.modificarOpcion(ID_OPCION, "Nueva descripción",
                    List.of(item(10, "Sí, siempre"), item(11, "No, nunca")), ID_USUARIO);

            verify(opcionDeRespuestaDAO).modificar(opcion);
            verify(gestorDeAuditoria).registrar(ID_USUARIO, "MODIFICACION", "OpcionDeRespuesta", ID_OPCION);
            assertThat(resultado.getDescripcion()).isEqualTo("Nueva descripción");
            assertThat(resultado.getItems())
                    .extracting(ItemOpcionDTO::getDescripcion)
                    .containsExactly("Sí, siempre", "No, nunca");
            assertThat(resultado.isEstructuraBloqueada()).isTrue();
        }

        @Test
        @DisplayName("si no la usa ninguna pregunta se pueden reordenar los ítems")
        void sinUsoReordena() {
            OpcionDeRespuesta opcion = opcionSiNo();
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcion));
            when(opcionDeRespuestaDAO.estaEnUso(ID_OPCION)).thenReturn(false);

            OpcionDeRespuestaDTO resultado = gestor.modificarOpcion(ID_OPCION, null,
                    List.of(item(11, "No"), item(10, "Sí")), ID_USUARIO);

            verify(opcionDeRespuestaDAO).modificar(opcion);
            assertThat(resultado.getItems())
                    .extracting(ItemOpcionDTO::getIdItemOpcion, ItemOpcionDTO::getOrdenVisualizacion)
                    .containsExactly(
                            tuple(11, 1),
                            tuple(10, 2));
        }

        @Test
        @DisplayName("con ítems inválidos falla antes de buscar la opción")
        void itemsInvalidos() {
            assertThatThrownBy(() -> gestor.modificarOpcion(ID_OPCION, null, List.of(item(10, "Sí")), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);
            verifyNoInteractions(opcionDeRespuestaDAO, gestorDeAuditoria);
        }
    }

    @Nested
    @DisplayName("bajaOpcion")
    class BajaOpcion {

        @Test
        @DisplayName("sin preguntas activas que la usen la da de baja y la audita")
        void sinPreguntas() {
            OpcionDeRespuesta opcion = opcionSiNo();
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcion));
            when(opcionDeRespuestaDAO.contarPreguntasActivas(ID_OPCION)).thenReturn(0L);

            gestor.bajaOpcion(ID_OPCION, ID_USUARIO);

            assertThat(opcion.isEstaActiva()).isFalse();
            verify(opcionDeRespuestaDAO).modificar(opcion);
            verify(gestorDeAuditoria).registrar(ID_USUARIO, "BAJA", "OpcionDeRespuesta", ID_OPCION);
        }

        @Test
        @DisplayName("con preguntas activas que la usan lanza EntidadEnUsoException y no la da de baja")
        void conPreguntas() {
            OpcionDeRespuesta opcion = opcionSiNo();
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcion));
            when(opcionDeRespuestaDAO.contarPreguntasActivas(ID_OPCION)).thenReturn(2L);

            assertThatThrownBy(() -> gestor.bajaOpcion(ID_OPCION, ID_USUARIO))
                    .isInstanceOf(EntidadEnUsoException.class)
                    .hasMessage("La opción de respuesta Sí/No está siendo usada en la base de datos y no puede eliminarse");
            assertThat(opcion.isEstaActiva()).isTrue();
            verify(opcionDeRespuestaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si ya estaba dada de baja lanza RecursoNoEncontradoException")
        void yaDadaDeBaja() {
            OpcionDeRespuesta opcion = opcionSiNo();
            opcion.setEstaActiva(false);
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcion));

            assertThatThrownBy(() -> gestor.bajaOpcion(ID_OPCION, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(opcionDeRespuestaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }
    }

    @Nested
    @DisplayName("buscarOpcionesActivas")
    class BuscarOpcionesActivas {

        @Test
        @DisplayName("devuelve solo las opciones activas")
        void soloActivas() {
            OpcionDeRespuesta activa = opcionSiNo();
            OpcionDeRespuesta inactiva = new OpcionDeRespuesta("Vieja", null);
            inactiva.setEstaActiva(false);
            when(opcionDeRespuestaDAO.buscarPorNombre("")).thenReturn(List.of(activa, inactiva));

            List<OpcionDeRespuestaDTO> resultado = gestor.buscarOpcionesActivas(null);

            assertThat(resultado).extracting(OpcionDeRespuestaDTO::getNombre).containsExactly("Sí/No");
        }
    }

    @Nested
    @DisplayName("obtenerOpcionDTO")
    class ObtenerOpcionDTO {

        @Test
        @DisplayName("devuelve la opción con sus ítems ordenados y la cantidad de preguntas")
        void activa() {
            when(opcionDeRespuestaDAO.buscarPorId(ID_OPCION)).thenReturn(Optional.of(opcionSiNo()));
            when(opcionDeRespuestaDAO.contarPreguntasActivas(ID_OPCION)).thenReturn(3L);

            OpcionDeRespuestaDTO resultado = gestor.obtenerOpcionDTO(ID_OPCION);

            assertThat(resultado.getIdOpcionDeRespuesta()).isEqualTo(ID_OPCION);
            assertThat(resultado.getCantidadPreguntas()).isEqualTo(3);
            assertThat(resultado.getItems()).extracting(ItemOpcionDTO::getDescripcion).containsExactly("Sí", "No");
        }
    }

    // ---- datos de prueba ----

    /** Opción activa "Sí/No" con id 1 y los ítems 10 ("Sí", orden 1) y 11 ("No", orden 2). */
    private static OpcionDeRespuesta opcionSiNo() {
        OpcionDeRespuesta opcion = new OpcionDeRespuesta("Sí/No", "Respuesta binaria");
        opcion.setIdOpcionDeRespuesta(ID_OPCION);
        opcion.agregarItem(itemGuardado(10, 1, "Sí"));
        opcion.agregarItem(itemGuardado(11, 2, "No"));
        return opcion;
    }

    /** Ítem como si viniera de la base: sin base de datos el id hay que ponerlo a mano. */
    private static ItemOpcion itemGuardado(int id, int orden, String descripcion) {
        ItemOpcion item = new ItemOpcion(orden, descripcion);
        item.setIdItemOpcion(id);
        return item;
    }

    /** Ítem que llega desde el formulario para un alta (todavía no tiene id). */
    private static ItemOpcionDTO itemNuevo(String descripcion) {
        return new ItemOpcionDTO(0, 0, descripcion);
    }

    /** Ítem que llega desde el formulario para una modificación: el orden es el de la lista. */
    private static ItemOpcionDTO item(int id, String descripcion) {
        return new ItemOpcionDTO(id, 0, descripcion);
    }
}
