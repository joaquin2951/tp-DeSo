package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IPuestoDAO;
import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.enums.TipoCompetencia;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.EntidadEnUsoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de {@link GestorDePuestos}
 */
@ExtendWith(MockitoExtension.class)
class GestorDePuestosTest {

    private static final int ID_USUARIO = 7;

    @Mock
    private IPuestoDAO puestoDAO;
    @Mock
    private GestorDeCompetencias gestorDeCompetencias;
    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorDePuestos gestor;

    private Competencia liderazgo;
    private Competencia comunicacion;
    private Competencia trabajoEnEquipo;

    @BeforeEach
    void crearCompetencias() {
        liderazgo = competencia(1, "Liderazgo");
        comunicacion = competencia(2, "Comunicación");
        trabajoEnEquipo = competencia(3, "Trabajo en equipo");
    }

    @Nested
    @DisplayName("altaPuesto")
    class AltaPuesto {

        @Test
        @DisplayName("con datos válidos guarda el puesto, lo audita y devuelve sus competencias ordenadas por nombre")
        void datosValidos() {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());
            when(puestoDAO.existeNombreActivoEnEmpresa("Analista", "ACME", 100)).thenReturn(false);
            when(gestorDeCompetencias.obtenerCompetencia(1)).thenReturn(liderazgo);
            when(gestorDeCompetencias.obtenerCompetencia(2)).thenReturn(comunicacion);

            PuestoDTO resultado = gestor.altaPuesto(100, "Analista", "Analista funcional", "ACME",
                    List.of(requerida(1, 6.0), requerida(2, 4.5)), ID_USUARIO);

            ArgumentCaptor<Puesto> guardado = ArgumentCaptor.forClass(Puesto.class);
            verify(puestoDAO).guardar(guardado.capture());
            assertThat(guardado.getValue().getCompetenciasRequeridas()).hasSize(2);
            verify(gestorDeAuditoria).registrar(eq(ID_USUARIO), eq("ALTA"), eq("Puesto"), anyInt());

            assertThat(resultado.getCodigo()).isEqualTo(100);
            assertThat(resultado.getNombre()).isEqualTo("Analista");
            assertThat(resultado.getNombreEmpresa()).isEqualTo("ACME");
            assertThat(resultado.getCompetencias())
                    .extracting(PuestoCompetenciaDTO::getNombreCompetencia)
                    .containsExactly("Comunicación", "Liderazgo");
            assertThat(resultado.getCompetencias())
                    .extracting(PuestoCompetenciaDTO::getPuntajeMinimo)
                    .containsExactly(4.5, 6.0);
        }

        @ParameterizedTest(name = "competencias = {0}")
        @NullAndEmptySource
        @DisplayName("sin competencias requeridas, falla sin tocar la base")
        void sinCompetencias(List<PuestoCompetenciaDTO> competencias) {
            assertThatThrownBy(() -> gestor.altaPuesto(100, "Analista", null, "ACME", competencias, ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("El puesto necesita al menos una competencia requerida");
            verifyNoInteractions(puestoDAO, gestorDeAuditoria);
        }

        @Test
        @DisplayName("con una competencia repetida, falla")
        void competenciaRepetida() {
            assertThatThrownBy(() -> gestor.altaPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, 5.0), requerida(1, 7.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("La competencia 1 está repetida");
            verifyNoInteractions(puestoDAO);
        }

        @ParameterizedTest(name = "puntaje mínimo = {0}")
        @NullSource
        @ValueSource(doubles = {-0.5, 10.5})
        @DisplayName("con un puntaje mínimo fuera de 0 a 10, falla")
        void puntajeFueraDeRango(Double puntaje) {
            assertThatThrownBy(() -> gestor.altaPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, puntaje)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("El puntaje mínimo debe estar entre 0 y 10");
            verifyNoInteractions(puestoDAO);
        }

        @ParameterizedTest(name = "puntaje mínimo = {0}")
        @ValueSource(doubles = {0.0, 10.0})
        @DisplayName("acepta los extremos 0 y 10")
        void puntajeEnLosExtremos(double puntaje) {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());
            when(gestorDeCompetencias.obtenerCompetencia(1)).thenReturn(liderazgo);

            PuestoDTO resultado = gestor.altaPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, puntaje)), ID_USUARIO);

            assertThat(resultado.getCompetencias().get(0).getPuntajeMinimo()).isEqualTo(puntaje);
        }

        @Test
        @DisplayName("si el código ya existe, falla")
        void codigoDuplicado() {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(puesto(100, "Otro", "ACME")));

            assertThatThrownBy(() -> gestor.altaPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, 5.0)), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class)
                    .hasMessage("Ya existe un puesto con ese código.");
            verify(puestoDAO, never()).guardar(any());
        }

        @Test
        @DisplayName("si ya hay un puesto activo con ese nombre en la empresa, falla")
        void nombreDuplicadoEnLaEmpresa() {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());
            when(puestoDAO.existeNombreActivoEnEmpresa("Analista", "ACME", 100)).thenReturn(true);

            assertThatThrownBy(() -> gestor.altaPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, 5.0)), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class)
                    .hasMessage("Ya existe un puesto activo con ese nombre en la empresa.");
            verify(puestoDAO, never()).guardar(any());
        }

        @Test
        @DisplayName("si una competencia está dada de baja, falla sin guardar ni auditar")
        void competenciaDadaDeBaja() {
            trabajoEnEquipo.setEstaActivo(false);
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());
            when(gestorDeCompetencias.obtenerCompetencia(3)).thenReturn(trabajoEnEquipo);

            assertThatThrownBy(() -> gestor.altaPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(3, 5.0)), ID_USUARIO))
                    .isInstanceOf(ValidacionNegocioException.class)
                    .hasMessage("La competencia 3 está dada de baja");
            verify(puestoDAO, never()).guardar(any());
            verifyNoInteractions(gestorDeAuditoria);
        }
    }


    @Nested
    @DisplayName("modificarPuesto")
    class ModificarPuesto {

        private Puesto existente;

        @BeforeEach
        void crearPuestoExistente() {
            existente = puesto(100, "Analista", "ACME");
            existente.agregarCompetencia(liderazgo, 6.0);
            existente.agregarCompetencia(comunicacion, 4.0);
        }

        @Test
        @DisplayName("con cuestionarios generados, permite cambiar los puntajes mínimos de las mismas competencias")
        void cambiaPuntajesConCuestionarios() {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(existente));

            PuestoDTO resultado = gestor.modificarPuesto(100, "Analista Sr.", "Nueva", "ACME",
                    List.of(requerida(1, 8.0), requerida(2, 5.0)), ID_USUARIO);

            // las competencias no cambian, así que ni siquiera se consultan los cuestionarios
            verify(puestoDAO, never()).contarCuestionarios(anyInt());
            verify(puestoDAO).modificar(existente);
            verify(gestorDeAuditoria).registrar(eq(ID_USUARIO), eq("MODIFICACION"), eq("Puesto"), anyInt());
            assertThat(resultado.getNombre()).isEqualTo("Analista Sr.");
            assertThat(resultado.getDescripcion()).isEqualTo("Nueva");
            assertThat(resultado.getCompetencias())
                    .extracting(PuestoCompetenciaDTO::getPuntajeMinimo)
                    .containsExactly(5.0, 8.0); // Comunicación, Liderazgo
        }

        @Test
        @DisplayName("sin cuestionarios, permite agregar y quitar competencias")
        void cambiaCompetenciasSinCuestionarios() {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(existente));
            when(puestoDAO.contarCuestionarios(100)).thenReturn(0L);
            when(gestorDeCompetencias.obtenerCompetencia(3)).thenReturn(trabajoEnEquipo);

            // queda Liderazgo, se quita Comunicación y se agrega Trabajo en equipo
            PuestoDTO resultado = gestor.modificarPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, 6.0), requerida(3, 7.0)), ID_USUARIO);

            assertThat(existente.getCompetenciasRequeridas())
                    .extracting(pc -> pc.getCompetencia().getNombre())
                    .containsExactlyInAnyOrder("Liderazgo", "Trabajo en equipo");
            assertThat(resultado.getCompetencias())
                    .extracting(PuestoCompetenciaDTO::getNombreCompetencia)
                    .containsExactly("Liderazgo", "Trabajo en equipo");
        }

        @Test
        @DisplayName("con cuestionarios generados, no permite agregar ni quitar competencias")
        void cambiaCompetenciasConCuestionarios() {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(existente));
            when(puestoDAO.contarCuestionarios(100)).thenReturn(3L);

            assertThatThrownBy(() -> gestor.modificarPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, 6.0)), ID_USUARIO))
                    .isInstanceOf(EntidadEnUsoException.class)
                    .hasMessageContaining("no se pueden agregar ni quitar competencias");
            assertThat(existente.getCompetenciasRequeridas()).hasSize(2); // no se tocó
            verify(puestoDAO, never()).modificar(any());
        }

        @Test
        @DisplayName("si el nuevo nombre ya lo usa otro puesto activo de la empresa, falla")
        void nombreDuplicado() {
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(existente));
            when(puestoDAO.existeNombreActivoEnEmpresa("Gerente", "ACME", 100)).thenReturn(true);

            assertThatThrownBy(() -> gestor.modificarPuesto(100, "Gerente", null, "ACME",
                    List.of(requerida(1, 6.0), requerida(2, 4.0)), ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class);
            assertThat(existente.getNombre()).isEqualTo("Analista");
        }

        @Test
        @DisplayName("si el puesto no existe, falla")
        void puestoInexistente() {
            when(puestoDAO.buscarPorCodigo(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.modificarPuesto(999, "X", null, "ACME",
                    List.of(requerida(1, 5.0)), ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("No existe el puesto 999");
        }

        @Test
        @DisplayName("si el puesto está dado de baja, falla")
        void puestoDadoDeBaja() {
            existente.setEstaActivo(false);
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(existente));

            assertThatThrownBy(() -> gestor.modificarPuesto(100, "Analista", null, "ACME",
                    List.of(requerida(1, 6.0), requerida(2, 4.0)), ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("El puesto 100 está dado de baja");
        }
    }

    @Nested
    @DisplayName("bajaPuesto")
    class BajaPuesto {

        @Test
        @DisplayName("sin evaluaciones, lo da de baja (baja lógica) y lo audita")
        void sinEvaluaciones() {
            Puesto puesto = puesto(100, "Analista", "ACME");
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(puesto));
            when(puestoDAO.contarEvaluaciones(100)).thenReturn(0L);

            gestor.bajaPuesto(100, ID_USUARIO);

            assertThat(puesto.isEstaActivo()).isFalse();
            verify(puestoDAO).modificar(puesto);
            verify(puestoDAO, never()).eliminar(anyInt()); // no se borra de la base
            verify(gestorDeAuditoria).registrar(eq(ID_USUARIO), eq("BAJA"), eq("Puesto"), anyInt());
        }

        @Test
        @DisplayName("con evaluaciones, falla y el puesto sigue activo")
        void conEvaluaciones() {
            Puesto puesto = puesto(100, "Analista", "ACME");
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(puesto));
            when(puestoDAO.contarEvaluaciones(100)).thenReturn(2L);

            assertThatThrownBy(() -> gestor.bajaPuesto(100, ID_USUARIO))
                    .isInstanceOf(EntidadEnUsoException.class)
                    .hasMessage("El puesto Analista está siendo usado en la base de datos y no puede eliminarse");
            assertThat(puesto.isEstaActivo()).isTrue();
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si ya estaba dado de baja, falla")
        void yaDadoDeBaja() {
            Puesto puesto = puesto(100, "Analista", "ACME");
            puesto.setEstaActivo(false);
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(puesto));

            assertThatThrownBy(() -> gestor.bajaPuesto(100, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            verify(puestoDAO, never()).contarEvaluaciones(anyInt());
        }
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {

        @Test
        @DisplayName("buscarPuestosActivos descarta los dados de baja y trata los filtros nulos como vacíos")
        void buscarPuestosActivos() {
            Puesto activo = puesto(100, "Analista", "ACME");
            Puesto inactivo = puesto(101, "Cadete", "ACME");
            inactivo.setEstaActivo(false);
            when(puestoDAO.buscarPorFiltros("", "", "ACME")).thenReturn(List.of(activo, inactivo));

            List<PuestoDTO> resultado = gestor.buscarPuestosActivos(null, null, "  ACME ");

            assertThat(resultado).extracting(PuestoDTO::getCodigo).containsExactly(100);
        }

        @Test
        @DisplayName("obtenerPuestoDTO de un puesto dado de baja, falla")
        void obtenerPuestoDadoDeBaja() {
            Puesto puesto = puesto(100, "Analista", "ACME");
            puesto.setEstaActivo(false);
            when(puestoDAO.buscarPorCodigo(100)).thenReturn(Optional.of(puesto));

            assertThatThrownBy(() -> gestor.obtenerPuestoDTO(100))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }
    }

    // Datos de prueba
    private static Competencia competencia(int codigo, String nombre) {
        return new Competencia(codigo, nombre, "Descripción de " + nombre, TipoCompetencia.ACTITUDINAL);
    }

    private static Puesto puesto(int codigo, String nombre, String empresa) {
        Puesto puesto = new Puesto(codigo, nombre, empresa, null);
        puesto.setIdPuesto(codigo + 1000);
        return puesto;
    }

    private static PuestoCompetenciaDTO requerida(int codigoCompetencia, Double puntajeMinimo) {
        return new PuestoCompetenciaDTO(codigoCompetencia, null, puntajeMinimo);
    }
}
