package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IPreguntaDAO;
import com.prueba.pruebatp.DTO.OpcionDTO;
import com.prueba.pruebatp.DTO.PreguntaDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.Factor;
import com.prueba.pruebatp.domain.ItemOpcion;
import com.prueba.pruebatp.domain.Opcion;
import com.prueba.pruebatp.domain.OpcionDeRespuesta;
import com.prueba.pruebatp.domain.Pregunta;
import com.prueba.pruebatp.enums.TipoCompetencia;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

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
 * Pruebas unitarias de {@link GestorDePreguntas}.
 */
@ExtendWith(MockitoExtension.class)
class GestorDePreguntasTest {

    private static final int ID_USUARIO = 7;

    @Mock
    private IPreguntaDAO preguntaDAO;
    @Mock
    private GestorDeFactores gestorDeFactores;
    @Mock
    private GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas;
    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorDePreguntas gestor;

    private Competencia liderazgo;
    private Factor tomaDeDecisiones;
    private OpcionDeRespuesta frecuencia;
    private ItemOpcion itemSiempre;
    private ItemOpcion itemNunca;
    private OpcionDeRespuesta siNo;
    private ItemOpcion itemSi;
    private ItemOpcion itemNo;

    @BeforeEach
    void crearDatosBase() {
        liderazgo = new Competencia(1, "Liderazgo", "Descripción de Liderazgo", TipoCompetencia.ACTITUDINAL);
        tomaDeDecisiones = factor(10, "Toma de decisiones", liderazgo);

        frecuencia = opcionDeRespuesta(1, "Frecuencia");
        itemSiempre = agregarItem(frecuencia, 101, 1, "Siempre");
        itemNunca = agregarItem(frecuencia, 102, 2, "Nunca");

        siNo = opcionDeRespuesta(2, "Sí / No");
        itemSi = agregarItem(siNo, 201, 1, "Sí");
        itemNo = agregarItem(siNo, 202, 2, "No");
    }

    @Nested
    @DisplayName("altaPregunta")
    class AltaPregunta {

        // Verifica que con datos válidos y ponderaciones que suman 10 se guarda una vez,
        // se registra ALTA en auditoría y se devuelve el DTO con opciones ordenadas.
        @Test
        @DisplayName("con datos válidos guarda la pregunta una vez, registra ALTA en auditoría y devuelve el DTO")
        void altaCorrecta() {
            when(gestorDeFactores.obtenerFactor(10)).thenReturn(tomaDeDecisiones);
            when(preguntaDAO.existePorNombreEnFactor("Decisión rápida", 10)).thenReturn(false);
            when(preguntaDAO.existePorPreguntaEnFactor("¿Cómo decide bajo presión?", 10)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            // Se envían desordenadas para comprobar que el DTO resultante las ordena por ordenVisualizacion
            PreguntaDTO resultado = gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", "Evalúa rapidez",
                    10, 1, List.of(opcion(102, 4.0), opcion(101, 6.0)), ID_USUARIO);

            ArgumentCaptor<Pregunta> guardada = ArgumentCaptor.forClass(Pregunta.class);
            verify(preguntaDAO).guardar(guardada.capture());
            assertThat(guardada.getValue().getOpciones()).hasSize(2);
            verify(gestorDeAuditoria).registrar(eq(ID_USUARIO), eq("ALTA"), eq("Pregunta"), anyInt());

            assertThat(resultado.getNombre()).isEqualTo("Decisión rápida");
            assertThat(resultado.getPregunta()).isEqualTo("¿Cómo decide bajo presión?");
            assertThat(resultado.getCodigoCompetencia()).isEqualTo(1);
            assertThat(resultado.getCodigoFactor()).isEqualTo(10);
            assertThat(resultado.getIdOpcionDeRespuesta()).isEqualTo(1);
            assertThat(resultado.getOpciones())
                    .extracting(OpcionDTO::getIdItemOpcion, OpcionDTO::getPonderacion)
                    .containsExactly(tuple(101, 6.0), tuple(102, 4.0));
        }

        // Verifica que una ponderación igual a 0 es válida siempre que el total sume 10.
        @Test
        @DisplayName("acepta ponderación en cero cuando la suma total es 10")
        void ponderacionCeroValida() {
            when(gestorDeFactores.obtenerFactor(10)).thenReturn(tomaDeDecisiones);
            when(preguntaDAO.existePorNombreEnFactor("Decisión rápida", 10)).thenReturn(false);
            when(preguntaDAO.existePorPreguntaEnFactor("¿Cómo decide bajo presión?", 10)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            PreguntaDTO resultado = gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, 0.0), opcion(102, 10.0)), ID_USUARIO);

            verify(preguntaDAO).guardar(any(Pregunta.class));
            verify(gestorDeAuditoria).registrar(eq(ID_USUARIO), eq("ALTA"), eq("Pregunta"), anyInt());
            assertThat(resultado.getOpciones())
                    .extracting(OpcionDTO::getPonderacion)
                    .containsExactly(0.0, 10.0);
        }

        // Verifica que si las ponderaciones suman 9 se lanza ValidacionNegocioException sin guardar ni auditar.
        @Test
        @DisplayName("con ponderaciones que suman 9 falla sin guardar ni auditar")
        void ponderacionesQueSumanNueve() {
            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, 4.0), opcion(102, 5.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verifyNoInteractions(preguntaDAO, gestorDeFactores, gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que una ponderación negativa (incluso sumando 10) lanza ValidacionNegocioException sin guardar ni auditar.
        @Test
        @DisplayName("con ponderación negativa falla sin guardar ni auditar")
        void ponderacionNegativa() {
            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, -2.0), opcion(102, 12.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verifyNoInteractions(preguntaDAO, gestorDeFactores, gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica otros casos inválidos de ponderaciones: lista nula, vacía, con una sola opción, ponderación nula o suma > 10.
        @ParameterizedTest(name = "{0}")
        @MethodSource("ponderacionesInvalidas")
        @DisplayName("con lista de opciones o ponderaciones inválidas falla sin tocar dependencias")
        void otrasPonderacionesInvalidas(String descripcion, List<OpcionDTO> opciones) {
            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, opciones, ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verifyNoInteractions(preguntaDAO, gestorDeFactores, gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        static Stream<Arguments> ponderacionesInvalidas() {
            return Stream.of(
                    Arguments.of("lista nula", null),
                    Arguments.of("lista vacía", List.of()),
                    Arguments.of("menos de dos opciones", List.of(opcion(101, 10.0))),
                    Arguments.of("ponderación nula", List.of(opcion(101, null), opcion(102, 10.0))),
                    Arguments.of("suma mayor a 10", List.of(opcion(101, 6.0), opcion(102, 5.0)))
            );
        }

        // Verifica que si ya existe una pregunta con el mismo nombre en el factor lanza DatoDuplicadoException y no guarda.
        @Test
        @DisplayName("si ya existe el nombre en el factor falla sin guardar ni auditar")
        void nombreRepetidoEnFactor() {
            when(gestorDeFactores.obtenerFactor(10)).thenReturn(tomaDeDecisiones);
            when(preguntaDAO.existePorNombreEnFactor("Decisión rápida", 10)).thenReturn(true);

            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class);

            verify(preguntaDAO, never()).guardar(any());
            verifyNoInteractions(gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que si ya existe una pregunta con el mismo texto en el factor lanza DatoDuplicadoException y no guarda.
        @Test
        @DisplayName("si ya existe el texto de la pregunta en el factor falla sin guardar ni auditar")
        void textoRepetidoEnFactor() {
            when(gestorDeFactores.obtenerFactor(10)).thenReturn(tomaDeDecisiones);
            when(preguntaDAO.existePorNombreEnFactor("Otro nombre", 10)).thenReturn(false);
            when(preguntaDAO.existePorPreguntaEnFactor("¿Cómo decide bajo presión?", 10)).thenReturn(true);

            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Otro nombre", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class);

            verify(preguntaDAO, never()).guardar(any());
            verifyNoInteractions(gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que no se puede dar de alta una pregunta sobre un factor dado de baja.
        @Test
        @DisplayName("si el factor está dado de baja falla sin guardar ni auditar")
        void factorDadoDeBaja() {
            tomaDeDecisiones.setEstaActivo(false);
            when(gestorDeFactores.obtenerFactor(10)).thenReturn(tomaDeDecisiones);

            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verifyNoInteractions(preguntaDAO, gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que no se puede dar de alta una pregunta con una opción de respuesta dada de baja.
        @Test
        @DisplayName("si la opción de respuesta está dada de baja falla sin guardar ni auditar")
        void opcionDeRespuestaDadaDeBaja() {
            frecuencia.setEstaActiva(false);
            when(gestorDeFactores.obtenerFactor(10)).thenReturn(tomaDeDecisiones);
            when(preguntaDAO.existePorNombreEnFactor("Decisión rápida", 10)).thenReturn(false);
            when(preguntaDAO.existePorPreguntaEnFactor("¿Cómo decide bajo presión?", 10)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verify(preguntaDAO, never()).guardar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }

        // Verifica que si alguno de los ítems recibidos no pertenece a la opción de respuesta elegida falla sin guardar.
        @Test
        @DisplayName("si un ítem no pertenece a la opción de respuesta falla sin guardar ni auditar")
        void itemNoPerteneceAOpcionDeRespuesta() {
            when(gestorDeFactores.obtenerFactor(10)).thenReturn(tomaDeDecisiones);
            when(preguntaDAO.existePorNombreEnFactor("Decisión rápida", 10)).thenReturn(false);
            when(preguntaDAO.existePorPreguntaEnFactor("¿Cómo decide bajo presión?", 10)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            assertThatThrownBy(() -> gestor.altaPregunta(
                    "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    10, 1, List.of(opcion(101, 5.0), opcion(999, 5.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verify(preguntaDAO, never()).guardar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }
    }

    @Nested
    @DisplayName("modificarPregunta")
    class ModificarPregunta {

        private Pregunta existente;
        private Opcion opcionSiempre;
        private Opcion opcionNunca;

        @BeforeEach
        void crearPreguntaExistente() {
            existente = new Pregunta("Decisión rápida", "¿Cómo decide bajo presión?", "Desc original", tomaDeDecisiones);
            existente.setIdPregunta(50);
            opcionSiempre = new Opcion(existente, itemSiempre, 6.0);
            opcionNunca = new Opcion(existente, itemNunca, 4.0);
        }

        // Verifica que al mantener la misma opción de respuesta se actualizan las ponderaciones
        // de las instancias existentes sin crear nuevas opciones.
        @Test
        @DisplayName("con la misma opción de respuesta actualiza las ponderaciones sin crear opciones nuevas")
        void mismaOpcionDeRespuesta() {
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Decisión ágil", 10, 50)).thenReturn(false);
            when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿Actúa rápido?", 10, 50)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            PreguntaDTO resultado = gestor.modificarPregunta(
                    50, "Decisión ágil", "¿Actúa rápido?", "Desc nueva",
                    1, List.of(opcion(101, 3.0), opcion(102, 7.0)), ID_USUARIO);

            assertThat(existente.getOpciones()).containsExactly(opcionSiempre, opcionNunca);
            assertThat(opcionSiempre.getPonderacion()).isEqualTo(3.0);
            assertThat(opcionNunca.getPonderacion()).isEqualTo(7.0);
            assertThat(opcionSiempre.isEstaActiva()).isTrue();
            assertThat(opcionNunca.isEstaActiva()).isTrue();

            verify(preguntaDAO).modificar(existente);
            verify(gestorDeAuditoria).registrar(ID_USUARIO, "MODIFICACION", "Pregunta", 50);
            assertThat(resultado.getNombre()).isEqualTo("Decisión ágil");
            assertThat(resultado.getOpciones())
                    .extracting(OpcionDTO::getPonderacion)
                    .containsExactly(3.0, 7.0);
        }

        // Verifica que se puede conservar la misma opción de respuesta aunque haya sido dada de baja posteriormente.
        @Test
        @DisplayName("permite mantener la misma opción de respuesta aunque esté dada de baja")
        void mismaOpcionDadaDeBajaSePermite() {
            frecuencia.setEstaActiva(false);
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Decisión ágil", 10, 50)).thenReturn(false);
            when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿Actúa rápido?", 10, 50)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            gestor.modificarPregunta(
                    50, "Decisión ágil", "¿Actúa rápido?", "Desc nueva",
                    1, List.of(opcion(101, 2.0), opcion(102, 8.0)), ID_USUARIO);

            assertThat(opcionSiempre.getPonderacion()).isEqualTo(2.0);
            assertThat(opcionNunca.getPonderacion()).isEqualTo(8.0);
            verify(preguntaDAO).modificar(existente);
            verify(gestorDeAuditoria).registrar(ID_USUARIO, "MODIFICACION", "Pregunta", 50);
        }

        // Verifica que al cambiar a otra opción de respuesta las opciones anteriores quedan inactivas
        // y se crean las nuevas opciones activas.
        @Test
        @DisplayName("con otra opción de respuesta desactiva las opciones anteriores y crea las nuevas")
        void otraOpcionDeRespuesta() {
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Decisión rápida", 10, 50)).thenReturn(false);
            when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿Decide rápido?", 10, 50)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(2)).thenReturn(siNo);

            PreguntaDTO resultado = gestor.modificarPregunta(
                    50, "Decisión rápida", "¿Decide rápido?", "Desc",
                    2, List.of(opcion(201, 8.0), opcion(202, 2.0)), ID_USUARIO);

            assertThat(opcionSiempre.isEstaActiva()).isFalse();
            assertThat(opcionNunca.isEstaActiva()).isFalse();

            List<Opcion> nuevasActivas = existente.getOpciones().stream()
                    .filter(Opcion::isEstaActiva)
                    .toList();
            assertThat(existente.getOpciones()).hasSize(4);
            assertThat(nuevasActivas).hasSize(2);
            assertThat(nuevasActivas)
                    .extracting(o -> o.getItemOpcion().getIdItemOpcion(), Opcion::getPonderacion)
                    .containsExactly(tuple(201, 8.0), tuple(202, 2.0));

            verify(preguntaDAO).modificar(existente);
            verify(gestorDeAuditoria).registrar(ID_USUARIO, "MODIFICACION", "Pregunta", 50);
            assertThat(resultado.getIdOpcionDeRespuesta()).isEqualTo(2);
            assertThat(resultado.getOpciones())
                    .extracting(OpcionDTO::getIdItemOpcion, OpcionDTO::getPonderacion)
                    .containsExactly(tuple(201, 8.0), tuple(202, 2.0));
        }

        // Verifica que no se permite cambiar a una nueva opción de respuesta que esté dada de baja.
        @Test
        @DisplayName("al cambiar a otra opción de respuesta dada de baja falla sin modificar ni auditar")
        void otraOpcionDeRespuestaDadaDeBaja() {
            siNo.setEstaActiva(false);
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Decisión rápida", 10, 50)).thenReturn(false);
            when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿Decide rápido?", 10, 50)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(2)).thenReturn(siNo);

            assertThatThrownBy(() -> gestor.modificarPregunta(
                    50, "Decisión rápida", "¿Decide rápido?", "Desc",
                    2, List.of(opcion(201, 8.0), opcion(202, 2.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            assertThat(opcionSiempre.isEstaActiva()).isTrue();
            assertThat(opcionNunca.isEstaActiva()).isTrue();
            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }

        // Verifica que intentar modificar una pregunta dada de baja lanza RecursoNoEncontradoException.
        @Test
        @DisplayName("si la pregunta está dada de baja falla con RecursoNoEncontradoException")
        void preguntaDadaDeBaja() {
            existente.setEstaActiva(false);
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));

            assertThatThrownBy(() -> gestor.modificarPregunta(
                    50, "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que intentar modificar una pregunta inexistente lanza RecursoNoEncontradoException.
        @Test
        @DisplayName("si la pregunta no existe falla con RecursoNoEncontradoException")
        void preguntaInexistente() {
            when(preguntaDAO.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.modificarPregunta(
                    999, "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que si otra pregunta del mismo factor ya tiene ese nombre lanza DatoDuplicadoException.
        @Test
        @DisplayName("si el nuevo nombre ya lo usa otra pregunta del factor falla sin modificar")
        void nombreDuplicadoEnOtraPregunta() {
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Nombre usado", 10, 50)).thenReturn(true);

            assertThatThrownBy(() -> gestor.modificarPregunta(
                    50, "Nombre usado", "¿Cómo decide bajo presión?", null,
                    1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que si otra pregunta del mismo factor ya tiene ese texto lanza DatoDuplicadoException.
        @Test
        @DisplayName("si el nuevo texto ya lo usa otra pregunta del factor falla sin modificar")
        void textoDuplicadoEnOtraPregunta() {
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Decisión rápida", 10, 50)).thenReturn(false);
            when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿Texto usado?", 10, 50)).thenReturn(true);

            assertThatThrownBy(() -> gestor.modificarPregunta(
                    50, "Decisión rápida", "¿Texto usado?", null,
                    1, List.of(opcion(101, 6.0), opcion(102, 4.0)), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }

        // Verifica que con la misma opción de respuesta falla si cambia la cantidad de ítems enviados.
        @Test
        @DisplayName("con la misma opción de respuesta y distinta cantidad de ítems falla")
        void mismaOpcionConCantidadDistintaDeItems() {
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Decisión rápida", 10, 50)).thenReturn(false);
            when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿Cómo decide bajo presión?", 10, 50)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            assertThatThrownBy(() -> gestor.modificarPregunta(
                    50, "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    1, List.of(opcion(101, 4.0), opcion(102, 4.0), opcion(103, 2.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }

        // Verifica que con la misma opción de respuesta falla si falta la ponderación de alguno de sus ítems.
        @Test
        @DisplayName("con la misma opción de respuesta y un ítem faltante falla")
        void mismaOpcionConItemFaltante() {
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(existente));
            when(preguntaDAO.existeOtraPorNombreEnFactor("Decisión rápida", 10, 50)).thenReturn(false);
            when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿Cómo decide bajo presión?", 10, 50)).thenReturn(false);
            when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(frecuencia);

            assertThatThrownBy(() -> gestor.modificarPregunta(
                    50, "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    1, List.of(opcion(101, 5.0), opcion(999, 5.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }

        // Verifica que las ponderaciones inválidas al modificar fallan antes de consultar la base.
        @Test
        @DisplayName("con ponderaciones inválidas falla sin consultar la base ni auditar")
        void ponderacionesInvalidasAlModificar() {
            assertThatThrownBy(() -> gestor.modificarPregunta(
                    50, "Decisión rápida", "¿Cómo decide bajo presión?", null,
                    1, List.of(opcion(101, 4.0), opcion(102, 5.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class);

            verifyNoInteractions(preguntaDAO, gestorOpcionesDeRespuestas, gestorDeAuditoria);
        }
    }

    @Nested
    @DisplayName("bajaPregunta")
    class BajaPregunta {

        // Verifica que la baja es lógica (estaActiva = false), modifica sin eliminar físicamente y audita BAJA.
        @Test
        @DisplayName("da de baja lógicamente la pregunta y registra BAJA en auditoría")
        void bajaLogicaExitosa() {
            Pregunta pregunta = preguntaActivaConFrecuencia(50);
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(pregunta));

            gestor.bajaPregunta(50, ID_USUARIO);

            assertThat(pregunta.isEstaActiva()).isFalse();
            verify(preguntaDAO).modificar(pregunta);
            verify(preguntaDAO, never()).eliminar(anyInt());
            verify(gestorDeAuditoria).registrar(ID_USUARIO, "BAJA", "Pregunta", 50);
        }

        // Verifica que dar de baja una pregunta inexistente lanza RecursoNoEncontradoException sin auditar.
        @Test
        @DisplayName("si la pregunta no existe falla sin modificar ni auditar")
        void bajaPreguntaInexistente() {
            when(preguntaDAO.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.bajaPregunta(999, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }

        // Verifica que dar de baja una pregunta ya inactiva lanza RecursoNoEncontradoException sin auditar.
        @Test
        @DisplayName("si la pregunta ya estaba dada de baja falla sin modificar ni auditar")
        void bajaPreguntaYaDadaDeBaja() {
            Pregunta pregunta = preguntaActivaConFrecuencia(50);
            pregunta.setEstaActiva(false);
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(pregunta));

            assertThatThrownBy(() -> gestor.bajaPregunta(50, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class);

            verify(preguntaDAO, never()).modificar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {

        // Verifica que buscar sin competencia, sin factor y con nombre nulo/vacío/espacios lanza ValidacionNegocioException.
        @ParameterizedTest(name = "nombre = \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = "   ")
        @DisplayName("buscarPreguntas sin ningún criterio falla sin consultar la base")
        void buscarSinCriterios(String nombre) {
            assertThatThrownBy(() -> gestor.buscarPreguntas(null, null, nombre))
                    .isInstanceOf(ValidacionNegocioException.class);

            verifyNoInteractions(preguntaDAO);
        }

        // Verifica que buscar con filtros válidos recorta el nombre, descarta opciones inactivas y ordena por ordenVisualizacion.
        @Test
        @DisplayName("buscarPreguntas con filtros válidos hace trim del nombre y devuelve solo opciones activas ordenadas")
        void buscarConFiltrosValidos() {
            Pregunta pregunta = new Pregunta("Decisión rápida", "¿Cómo decide?", "Desc", tomaDeDecisiones);
            pregunta.setIdPregunta(50);
            Opcion opcionInactiva = new Opcion(pregunta, itemSi, 10.0);
            opcionInactiva.setEstaActiva(false);
            new Opcion(pregunta, itemNunca, 4.0);   // orden 2
            new Opcion(pregunta, itemSiempre, 6.0); // orden 1

            when(preguntaDAO.buscarPorFiltros(1, null, "Decisión")).thenReturn(List.of(pregunta));

            List<PreguntaDTO> resultado = gestor.buscarPreguntas(1, null, "  Decisión  ");

            verify(preguntaDAO).buscarPorFiltros(1, null, "Decisión");
            assertThat(resultado).hasSize(1);
            assertThat(resultado.get(0).getIdOpcionDeRespuesta()).isEqualTo(1);
            assertThat(resultado.get(0).getOpciones())
                    .extracting(OpcionDTO::getIdItemOpcion, OpcionDTO::getPonderacion)
                    .containsExactly(tuple(101, 6.0), tuple(102, 4.0));
        }

        // Verifica que obtenerPregunta devuelve el DTO completo para una pregunta activa.
        @Test
        @DisplayName("obtenerPregunta devuelve el DTO de una pregunta activa")
        void obtenerPreguntaActiva() {
            Pregunta pregunta = preguntaActivaConFrecuencia(50);
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(pregunta));

            PreguntaDTO resultado = gestor.obtenerPregunta(50);

            assertThat(resultado.getIdPregunta()).isEqualTo(50);
            assertThat(resultado.getNombre()).isEqualTo("Decisión rápida");
            assertThat(resultado.getCodigoCompetencia()).isEqualTo(1);
            assertThat(resultado.getCodigoFactor()).isEqualTo(10);
            assertThat(resultado.getOpciones()).hasSize(2);
        }

        // Verifica que obtenerPregunta falla con RecursoNoEncontradoException si la pregunta está dada de baja.
        @Test
        @DisplayName("obtenerPregunta de una pregunta dada de baja falla")
        void obtenerPreguntaDadaDeBaja() {
            Pregunta pregunta = preguntaActivaConFrecuencia(50);
            pregunta.setEstaActiva(false);
            when(preguntaDAO.findById(50)).thenReturn(Optional.of(pregunta));

            assertThatThrownBy(() -> gestor.obtenerPregunta(50))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }

        // Verifica que obtenerPregunta falla con RecursoNoEncontradoException si la pregunta no existe.
        @Test
        @DisplayName("obtenerPregunta de una pregunta inexistente falla")
        void obtenerPreguntaInexistente() {
            when(preguntaDAO.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.obtenerPregunta(999))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }
    }

    // Datos de prueba
    private static Factor factor(int codigo, String nombre, Competencia competencia) {
        Factor factor = new Factor(codigo, nombre, "Descripción de " + nombre, 1);
        factor.setCompetencia(competencia);
        return factor;
    }

    private static OpcionDeRespuesta opcionDeRespuesta(int id, String nombre) {
        OpcionDeRespuesta opcion = new OpcionDeRespuesta(nombre, "Descripción de " + nombre);
        opcion.setIdOpcionDeRespuesta(id);
        return opcion;
    }

    private static ItemOpcion agregarItem(OpcionDeRespuesta conjunto, int idItem, int orden, String descripcion) {
        ItemOpcion item = new ItemOpcion(orden, descripcion);
        item.setIdItemOpcion(idItem);
        conjunto.agregarItem(item);
        return item;
    }

    private Pregunta preguntaActivaConFrecuencia(int idPregunta) {
        Pregunta pregunta = new Pregunta("Decisión rápida", "¿Cómo decide bajo presión?", "Desc", tomaDeDecisiones);
        pregunta.setIdPregunta(idPregunta);
        new Opcion(pregunta, itemSiempre, 6.0);
        new Opcion(pregunta, itemNunca, 4.0);
        return pregunta;
    }

    private static OpcionDTO opcion(int idItemOpcion, Double ponderacion) {
        return new OpcionDTO(idItemOpcion, 0, null, ponderacion);
    }
}
