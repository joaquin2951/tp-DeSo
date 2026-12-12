package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICompetenciaDAO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.enums.TipoCompetencia;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.EntidadEnUsoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;



/**
 * Pruebas unitarias de {@link GestorDeCompetencias}
 */
@ExtendWith(MockitoExtension.class)
public class GestorDeCompetenciasTest {

    private static final int ID_USUARIO = 7;

    @Mock
    private ICompetenciaDAO competenciaDAO;

    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorDeCompetencias gestorDeCompetencias;

    

    @Nested
    @DisplayName("altaCompetencia")
    class AltaCompetencia {

        @Test
        @DisplayName("con datos validos guarda la competencia y registra la auditoria")
        void datosvalidos() {
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());
            when(competenciaDAO.existeNombreActivo("Competencia 1", 100)).thenReturn(false);

            CompetenciaDTO resultado = gestorDeCompetencias.altaCompetencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA, ID_USUARIO);

            ArgumentCaptor<Competencia> competenciaCaptor = ArgumentCaptor.forClass(Competencia.class);
            verify(competenciaDAO).guardar(competenciaCaptor.capture());
            assertThat(resultado).isNotNull();
            assertThat(resultado.getCodigo()).isEqualTo(100);
            assertThat(resultado.getNombre()).isEqualTo("Competencia 1");
            assertThat(resultado.getDescripcion()).isEqualTo("Descripcion");
            assertThat(resultado.getTipo()).isEqualTo(TipoCompetencia.TECNICA);
        }

        @Test
        @DisplayName("si ya existe una competencia con el mismo codigo lanza DatoDuplicadoException")
        void codigoDuplicado() {
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(new Competencia()));

            assertThatThrownBy(() -> gestorDeCompetencias.altaCompetencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA, ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class)
                    .hasMessage("Ya existe una competencia con ese código.");
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si ya existe una competencia activa con el mismo nombre lanza DatoDuplicadoException")
        void nombreDuplicado() {
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());
            when(competenciaDAO.existeNombreActivo("Competencia 1", 100)).thenReturn(true);

            assertThatThrownBy(() -> gestorDeCompetencias.altaCompetencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA, ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class)
                    .hasMessage("Ya existe una competencia activa con ese nombre.");
            verifyNoInteractions(gestorDeAuditoria);
        }
        
    }

    @Nested
    @DisplayName("modificarCompetencia")
    class ModificarCompetencia {

        @Test
        @DisplayName("con datos validos modifica la competencia y registra la auditoria")
        void datosvalidos() {
            Competencia competenciaExistente = new Competencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA);
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(competenciaExistente));
            when(competenciaDAO.existeNombreActivo("Competencia Modificada", 100)).thenReturn(false);

            CompetenciaDTO resultado = gestorDeCompetencias.modificarCompetencia(100, "Competencia Modificada", "Descripcion Modificada", TipoCompetencia.ACTITUDINAL, ID_USUARIO);

            assertThat(resultado).isNotNull();
            assertThat(resultado.getCodigo()).isEqualTo(100);
            assertThat(resultado.getNombre()).isEqualTo("Competencia Modificada");
            assertThat(resultado.getDescripcion()).isEqualTo("Descripcion Modificada");
            assertThat(resultado.getTipo()).isEqualTo(TipoCompetencia.ACTITUDINAL);
        }

        @Test
        @DisplayName("si ya existe una competencia activa con el mismo nombre lanza DatoDuplicadoException")
        void nombreDuplicado() {
            Competencia competenciaExistente = new Competencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA);
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(competenciaExistente));
            when(competenciaDAO.existeNombreActivo("Competencia Modificada", 100)).thenReturn(true);

            assertThatThrownBy(() -> gestorDeCompetencias.modificarCompetencia(100, "Competencia Modificada", "Descripcion Modificada", TipoCompetencia.ACTITUDINAL, ID_USUARIO))
                    .isInstanceOf(DatoDuplicadoException.class)
                    .hasMessage("Ya existe una competencia activa con ese nombre.");
            assertThat(competenciaExistente.getNombre()).isEqualTo("Competencia 1");
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si no existe una competencia con ese codigo lanza RecursoNoEncontradoException")
        void CompetenciaNoExiste() {
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestorDeCompetencias.modificarCompetencia(100, "Competencia Modificada", "Descripcion Modificada", TipoCompetencia.ACTITUDINAL, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("No existe la competencia " + 100);
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si la competencia con ese codigo está dada de baja lanza RecursoNoEncontradoException")
        void CompetenciaDadaDeBaja() {
            Competencia competenciaBajada = new Competencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA);
            competenciaBajada.setEstaActivo(false);
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(competenciaBajada));

            assertThatThrownBy(() -> gestorDeCompetencias.modificarCompetencia(100, "Competencia Modificada", "Descripcion Modificada", TipoCompetencia.ACTITUDINAL, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("La competencia " + 100 + " está dada de baja");
            assertThat(competenciaBajada.getNombre()).isEqualTo("Competencia 1");
            verifyNoInteractions(gestorDeAuditoria);
        }
    }

    @Nested
    @DisplayName("bajaCompetencia")
    class BajaCompetencia {

        @Test
        @DisplayName("si la competencia existe y no tiene factores ni puestos activos, la da de baja (baja lógica) y registra la auditoria")
        void bajaExitosa() {
            Competencia competenciaExistente = new Competencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA);
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(competenciaExistente));
            when(competenciaDAO.contarFactoresActivos(100)).thenReturn(0L);
            when(competenciaDAO.contarPuestosActivosQueLaRequieren(100)).thenReturn(0L);

            gestorDeCompetencias.bajaCompetencia(100, ID_USUARIO);

            assertThat(competenciaExistente.isEstaActivo()).isFalse();
        }

        @Test
        @DisplayName("si la competencia tiene factores activos lanza EntidadEnUsoException")
        void competenciaConFactoresActivos() {
            Competencia competenciaExistente = new Competencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA);
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(competenciaExistente));
            when(competenciaDAO.contarFactoresActivos(100)).thenReturn(2L);

            assertThatThrownBy(() -> gestorDeCompetencias.bajaCompetencia(100, ID_USUARIO))
                    .isInstanceOf(EntidadEnUsoException.class)
                    .hasMessage("La competencia Competencia 1 está siendo usada en la base de datos y no puede eliminarse");
            verifyNoInteractions(gestorDeAuditoria);
            assertThat(competenciaExistente.isEstaActivo()).isTrue();
        }

        @Test
        @DisplayName("si la competencia tiene puestos activos que la requieran lanza EntidadEnUsoException")
        void competenciaConPuestosActivos() {
            Competencia competenciaExistente = new Competencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA);
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(competenciaExistente));
            when(competenciaDAO.contarFactoresActivos(100)).thenReturn(0L);
            when(competenciaDAO.contarPuestosActivosQueLaRequieren(100)).thenReturn(2L);

            assertThatThrownBy(() -> gestorDeCompetencias.bajaCompetencia(100, ID_USUARIO))
                    .isInstanceOf(EntidadEnUsoException.class)
                    .hasMessage("La competencia Competencia 1 está siendo usada en la base de datos y no puede eliminarse");
            verifyNoInteractions(gestorDeAuditoria);
            assertThat(competenciaExistente.isEstaActivo()).isTrue();
        }

        @Test
        @DisplayName("si no existe una competencia con ese codigo lanza RecursoNoEncontradoException")
        void CompetenciaNoExiste() {
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestorDeCompetencias.bajaCompetencia(100, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("No existe la competencia " + 100);
            verifyNoInteractions(gestorDeAuditoria);
        }

        @Test
        @DisplayName("si la competencia con ese codigo ya está dada de baja lanza RecursoNoEncontradoException")
        void YaDadaDeBaja() {
            Competencia competenciaBajada = new Competencia(100, "Competencia 1", "Descripcion", TipoCompetencia.TECNICA);
            competenciaBajada.setEstaActivo(false);
            when(competenciaDAO.buscarPorCodigo(100)).thenReturn(Optional.of(competenciaBajada));

            assertThatThrownBy(() -> gestorDeCompetencias.modificarCompetencia(100, "Competencia Modificada", "Descripcion Modificada", TipoCompetencia.ACTITUDINAL, ID_USUARIO))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("La competencia " + 100 + " está dada de baja");
            verifyNoInteractions(gestorDeAuditoria);
        }
    }

}
