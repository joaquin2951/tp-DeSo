package com.prueba.pruebatp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IEvaluacionDAO;
import com.prueba.pruebatp.DAO.IRespuestaCandidatoDAO;
import com.prueba.pruebatp.DAO.IResultadoCompetenciaDAO;
import com.prueba.pruebatp.DTO.LineaOrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.OrdenDeMeritoDTO;
import com.prueba.pruebatp.domain.BloqueCuestionario;
import com.prueba.pruebatp.domain.BloquePregunta;
import com.prueba.pruebatp.domain.Candidato;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Evaluacion;
import com.prueba.pruebatp.domain.Factor;
import com.prueba.pruebatp.domain.Opcion;
import com.prueba.pruebatp.domain.Pregunta;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.domain.PuestoCompetencia;
import com.prueba.pruebatp.domain.RespuestaCandidato;
import com.prueba.pruebatp.domain.ResultadoCompetencia;
import com.prueba.pruebatp.domain.Usuario;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.ValidacionNegocioException;

/**
 * Pruebas unitarias de {@link GestorDeOrdenDeMerito}
 */
@ExtendWith(MockitoExtension.class)
public class GestorDeOrdenDeMeritoTest{

    private int IdEvaluacion = 0;
    private int IdCuestionario = 0;
    private int CodigoCompetencia = 0;
    private int CodigoPuesto = 0;

    @Mock
    private GestorDePuestos gestorDePuestos;
    @Mock
    private IEvaluacionDAO evaluacionDAO;
    @Mock
    private ICuestionarioDAO cuestionarioDAO;
    @Mock
    private IRespuestaCandidatoDAO respuestaDAO;
    @Mock
    private IResultadoCompetenciaDAO resultadoCompetenciaDAO;

    @InjectMocks
    private GestorDeOrdenDeMerito gestorDeOrdenDeMerito;

    private int idEvaluacion(){
        IdEvaluacion++;
        return IdEvaluacion;
    }
    private int idCuestionario(){
        IdCuestionario++;
        return IdCuestionario;
    }
    private int codigoCompetencia(){
        CodigoCompetencia++;
        return CodigoCompetencia;
    }
    private int codigoPuesto(){
        CodigoPuesto++;
        return CodigoPuesto;
    }

    // PARA ASOCIAR TODOS LOS OBJETOS PARA LAS SIMULACIONES
    void creartodo(boolean aprobado, int pond_op1, int pond_op2, int pond_op3, int pond_op4,
        Puesto puesto,
        List<Evaluacion> evaluaciones,
        Cuestionario cuestionario,
        Usuario usuario,
        Candidato candidato,
        List<ResultadoCompetencia> resultadosCompetencia,
        List<RespuestaCandidato> respuestasCandidato,
        List<Competencia> competencias,
        List<PuestoCompetencia> puestosCompetencia
    ){
        puesto.setCodigo(codigoPuesto());

        Evaluacion evaluacion1 = new Evaluacion();
        evaluacion1.setIdEvaluacion(idEvaluacion());
        evaluacion1.setPuesto(puesto);
        evaluaciones.clear();
        evaluaciones.add(evaluacion1);

        cuestionario.setIdCuestionario(idCuestionario());
        cuestionario.setEvaluacion(evaluacion1);
        // El estado de cuestionario debe colocarse en el constructor fuera del metodo

        candidato.setUsuario(usuario);

        cuestionario.setCandidato(candidato);

        Competencia comp1 = new Competencia(codigoCompetencia(), null, null, null);
        Competencia comp2 = new Competencia(codigoCompetencia(), null, null, null);
        competencias.clear();
        competencias.add(comp1);
        competencias.add(comp2);

        ResultadoCompetencia rc1 = new ResultadoCompetencia(cuestionario, comp1, aprobado ? 5 : 4);
        ResultadoCompetencia rc2 = new ResultadoCompetencia(cuestionario, comp2, 5);
        resultadosCompetencia.clear();
        resultadosCompetencia.add(rc1);
        resultadosCompetencia.add(rc2);

        Factor factor1 = new Factor(); factor1.setCompetencia(comp1);
        Factor factor2 = new Factor(); factor2.setCompetencia(comp2);

        Pregunta pregunta1 = new Pregunta(null, null, null, factor1);
        Pregunta pregunta2 = new Pregunta(null, null, null, factor2);
        Pregunta pregunta3 = new Pregunta(null, null, null, factor1);
        Pregunta pregunta4 = new Pregunta(null, null, null, factor2);

        // 2 por pregunta
        Opcion opcion1  = new Opcion(pregunta1, null, pond_op1);       opcion1.setEstaActiva(true);
        Opcion opcion11 = new Opcion(pregunta1, null, 10 - pond_op1);  opcion11.setEstaActiva(true);
        Opcion opcion2  = new Opcion(pregunta2, null, pond_op2);       opcion2.setEstaActiva(true);
        Opcion opcion22 = new Opcion(pregunta2, null, 10-pond_op2);    opcion22.setEstaActiva(true);
        Opcion opcion3  = new Opcion(pregunta3, null, pond_op3);       opcion3.setEstaActiva(true);
        Opcion opcion33 = new Opcion(pregunta3, null, 10-pond_op3);    opcion33.setEstaActiva(true);
        Opcion opcion4  = new Opcion(pregunta4, null, pond_op4);       opcion4.setEstaActiva(true);
        Opcion opcion44 = new Opcion(pregunta4, null, 10-pond_op4);    opcion44.setEstaActiva(true);

        pregunta1.setOpciones(new ArrayList<>(List.of(opcion1,opcion11)));
        pregunta2.setOpciones(new ArrayList<>(List.of(opcion2,opcion22)));
        pregunta3.setOpciones(new ArrayList<>(List.of(opcion3,opcion33)));
        pregunta4.setOpciones(new ArrayList<>(List.of(opcion4,opcion44)));

        BloquePregunta bloque1 = new BloquePregunta(1, new BloqueCuestionario(1, cuestionario), pregunta1);
        BloquePregunta bloque2 = new BloquePregunta(1, new BloqueCuestionario(2, cuestionario), pregunta2);
        BloquePregunta bloque3 = new BloquePregunta(1, new BloqueCuestionario(3, cuestionario), pregunta3);
        BloquePregunta bloque4 = new BloquePregunta(1, new BloqueCuestionario(4, cuestionario), pregunta4);
        
        RespuestaCandidato respuestacand1 = new RespuestaCandidato(bloque1, opcion1, null);
        RespuestaCandidato respuestacand2 = new RespuestaCandidato(bloque2, opcion2, null);
        RespuestaCandidato respuestacand3 = new RespuestaCandidato(bloque3, opcion3, null);
        RespuestaCandidato respuestacand4 = new RespuestaCandidato(bloque4, opcion4, null);
        respuestasCandidato.clear();
        respuestasCandidato.add(respuestacand1);
        respuestasCandidato.add(respuestacand2);
        respuestasCandidato.add(respuestacand3);
        respuestasCandidato.add(respuestacand4);

        PuestoCompetencia puestocomp1 = new PuestoCompetencia(puesto, comp1, 5);
        PuestoCompetencia puestocomp2 = new PuestoCompetencia(puesto, comp2, 5);
        puestosCompetencia.clear();
        puestosCompetencia.add(puestocomp1);
        puestosCompetencia.add(puestocomp2);
        puesto.setCompetenciasRequeridas(puestosCompetencia);
    }

    void asignarDependencias(
        Puesto puesto,
        List<Evaluacion> evaluaciones,
        Cuestionario cuestionario,
        Usuario usuario,
        Candidato candidato,
        List<ResultadoCompetencia> resultadosCompetencia,
        List<RespuestaCandidato> respuestasCandidato,
        List<Competencia> competencias,
        List<PuestoCompetencia> puestosCompetencia
    ) {
        Evaluacion evaluacion = evaluaciones.get(0);
        int idEvaluacion = evaluacion.getIdEvaluacion();
        int idCuestionario = cuestionario.getIdCuestionario();

        when(gestorDePuestos.buscarPuestoPorCodigo(puesto.getCodigo()))
                .thenReturn(puesto);
        when(evaluacionDAO.findById(idEvaluacion))
                .thenAnswer(invocation -> Optional.of(evaluacion));
        when(cuestionarioDAO.buscarPorEvaluacion(idEvaluacion))
                .thenAnswer(invocation -> new ArrayList<>(List.of(cuestionario)));
        if (cuestionario.getEstado() == EstadoCuestionario.COMPLETO) {
            when(respuestaDAO.buscarPorCuestionario(idCuestionario))
                    .thenAnswer(invocation -> new ArrayList<>(respuestasCandidato));
            when(resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario))
                    .thenAnswer(invocation -> new ArrayList<>(resultadosCompetencia));
        }
    }

    void crearAprobadoCorrecto(
        Puesto puesto,
        List<Evaluacion> evaluaciones,
        Cuestionario cuestionario,
        Usuario usuario,
        Candidato candidato,
        List<ResultadoCompetencia> resultadosCompetencia,
        List<RespuestaCandidato> respuestasCandidato,
        List<Competencia> competencias,
        List<PuestoCompetencia> puestosCompetencia
    ){
        creartodo(true, 10, 10, 10, 10,
            puesto,
            evaluaciones,
            cuestionario,
            usuario,
            candidato,
            resultadosCompetencia,
            respuestasCandidato,
            competencias,
            puestosCompetencia
        );
    }

    void crearNoAprobadoCorrecto(
        Puesto puesto,
        List<Evaluacion> evaluaciones,
        Cuestionario cuestionario,
        Usuario usuario,
        Candidato candidato,
        List<ResultadoCompetencia> resultadosCompetencia,
        List<RespuestaCandidato> respuestasCandidato,
        List<Competencia> competencias,
        List<PuestoCompetencia> puestosCompetencia
    ){
        creartodo(false, 10, 10 ,10, 10,
            puesto,
            evaluaciones,
            cuestionario,
            usuario,
            candidato,
            resultadosCompetencia,
            respuestasCandidato,
            competencias,
            puestosCompetencia
        );
    }

    void crearOrdenCorrecto(){}



    @Test
    @DisplayName("Si recibe un cuestionario completado y con todas las competencias cumpliendo el puntaje minimo, se espera el resultado APROBADO")
    void aprobadoCorrecto(){

        //Crear objetos
        Puesto puesto = new Puesto();
        List<Evaluacion> evaluaciones = new ArrayList<Evaluacion>();
        Usuario usuario = new Usuario();
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia = new ArrayList<PuestoCompetencia>();

        crearAprobadoCorrecto(puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);

        Optional<Evaluacion> evaluacion = Optional.of(evaluaciones.get(0));
        List<Cuestionario> cuestionarios = new ArrayList<>(List.of(cuestionario)); 
        int codigoPuesto = puesto.getCodigo();
        int idEvaluacion = evaluaciones.get(0).getIdEvaluacion();
        int idCuestionario = cuestionario.getIdCuestionario();
        List<Integer> ids = new ArrayList<>(List.of(idEvaluacion));

        when(gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto)).thenReturn(puesto);
        when(evaluacionDAO.findById(idEvaluacion)).thenReturn(evaluacion);
        when(cuestionarioDAO.buscarPorEvaluacion(idEvaluacion)).thenReturn(cuestionarios);
        when(respuestaDAO.buscarPorCuestionario(idCuestionario)).thenReturn(respuestasCandidato);
        when(resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario)).thenReturn(resultadosCompetencia);

        OrdenDeMeritoDTO resultado = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), ids);
        // Como recibio solo 1 evaluacion con solo 1 cuestionario, tiene solo 1 linea
        assertThat(resultado.getLineasRanking()).hasSize(1);

        String estadoFinal = resultado.getLineasRanking().get(0).getEstadoFinal();
        assertThat(estadoFinal).isEqualTo("APROBADO");
        
    }

    @Test
    @DisplayName("Si recibe una sola competencia debajo del mínimo, se espera NO_APROBADO")
    void noAprobadoCorrecto(){

        //Crear objetos
        Puesto puesto = new Puesto();
        List<Evaluacion> evaluaciones = new ArrayList<Evaluacion>();
        Usuario usuario = new Usuario();
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia = new ArrayList<PuestoCompetencia>();

        crearNoAprobadoCorrecto(puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);

        Optional<Evaluacion> evaluacion = Optional.of(evaluaciones.get(0));
        List<Cuestionario> cuestionarios = new ArrayList<>(List.of(cuestionario)); 
        int codigoPuesto = puesto.getCodigo();
        int idEvaluacion = evaluaciones.get(0).getIdEvaluacion();
        int idCuestionario = cuestionario.getIdCuestionario();
        List<Integer> ids = new ArrayList<>(List.of(idEvaluacion));

        when(gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto)).thenReturn(puesto);
        when(evaluacionDAO.findById(idEvaluacion)).thenReturn(evaluacion);
        when(cuestionarioDAO.buscarPorEvaluacion(idEvaluacion)).thenReturn(cuestionarios);
        when(respuestaDAO.buscarPorCuestionario(idCuestionario)).thenReturn(respuestasCandidato);
        when(resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario)).thenReturn(resultadosCompetencia);

        OrdenDeMeritoDTO resultado = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), ids);
        // Como recibio solo 1 evaluacion con solo 1 cuestionario, tiene solo 1 linea
        assertThat(resultado.getLineasRanking()).hasSize(1);

        String estadoFinal = resultado.getLineasRanking().get(0).getEstadoFinal();
        assertThat(estadoFinal).isEqualTo("NO_APROBADO");
        
    }

    @Test
    @DisplayName("Si recibe mas de un APROBADO, los ordena por puntaje final")
    void ordenCorrecto(){

        // Objetos para el primer cuestionario
        Puesto puesto = new Puesto();
        List<Evaluacion> evaluaciones = new ArrayList<Evaluacion>();
        Usuario usuario = new Usuario();
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia = new ArrayList<PuestoCompetencia>();

        // Para el segundo
        //Puesto puesto1 = new Puesto();
        List<Evaluacion> evaluaciones1 = new ArrayList<Evaluacion>();
        Usuario usuario1 = new Usuario();
        Candidato candidato1 = new Candidato();
        Cuestionario cuestionario1 = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato1, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia1 = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato1 = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias1 = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia1 = new ArrayList<PuestoCompetencia>();

        // Para el tercero
        //Puesto puesto2 = new Puesto();
        List<Evaluacion> evaluaciones2 = new ArrayList<Evaluacion>();
        Usuario usuario2 = new Usuario();
        Candidato candidato2 = new Candidato();
        Cuestionario cuestionario2 = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato2, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia2 = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato2 = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias2 = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia2 = new ArrayList<PuestoCompetencia>();

        creartodo(true,10,10,10,10,puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);
        creartodo(true,8,10,10,10,puesto,evaluaciones1,cuestionario1,usuario1,candidato1,resultadosCompetencia1,respuestasCandidato1,competencias1,puestosCompetencia1);
        creartodo(true,9,10,10,10,puesto,evaluaciones2,cuestionario2,usuario2,candidato2,resultadosCompetencia2,respuestasCandidato2,competencias2,puestosCompetencia2);

        // creartodo() reemplaza las competencias requeridas del puesto en cada llamada.
        // Restauramos las del primer cuestionario como las competencias comunes.
        puesto.setCompetenciasRequeridas(puestosCompetencia);

        // Los resultados del segundo y tercer cuestionario deben apuntar a esas mismas competencias.
        for (int i = 0; i < 2; i++) {
            resultadosCompetencia1.get(i).setCompetencia(competencias.get(i));
            resultadosCompetencia2.get(i).setCompetencia(competencias.get(i));
        }

        // Las respuestas siguen el orden comp1, comp2, comp1, comp2.
        for (int i = 0; i < 4; i++) {
            Competencia competenciaComun = competencias.get(i % 2);

            respuestasCandidato1.get(i).getBloquePregunta()
                    .getPregunta().getFactor().setCompetencia(competenciaComun);
            respuestasCandidato2.get(i).getBloquePregunta()
                    .getPregunta().getFactor().setCompetencia(competenciaComun);
        }

        // Objetos auxiliares para el 1er cuestionario
        Optional<Evaluacion> evaluacion = Optional.of(evaluaciones.get(0));
        List<Cuestionario> cuestionarios = new ArrayList<>(List.of(cuestionario)); 
        int codigoPuesto = puesto.getCodigo();
        int idEvaluacion = evaluaciones.get(0).getIdEvaluacion();
        int idCuestionario = cuestionario.getIdCuestionario();

        // Objetos auxiliares para el 2do cuestionario
        Optional<Evaluacion> evaluacion1 = Optional.of(evaluaciones1.get(0));
        List<Cuestionario> cuestionarios1 = new ArrayList<>(List.of(cuestionario1));
        int idEvaluacion1 = evaluaciones1.get(0).getIdEvaluacion();
        int idCuestionario1 = cuestionario1.getIdCuestionario();

        // Objetos auxiliares para el 3er cuestionario
        Optional<Evaluacion> evaluacion2 = Optional.of(evaluaciones2.get(0));
        List<Cuestionario> cuestionarios2 = new ArrayList<>(List.of(cuestionario2));
        int idEvaluacion2 = evaluaciones2.get(0).getIdEvaluacion();
        int idCuestionario2 = cuestionario2.getIdCuestionario();

        // Simular dependencias del 1er cuestionario
        when(gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto)).thenReturn(puesto);
        when(evaluacionDAO.findById(idEvaluacion)).thenReturn(evaluacion);
        when(cuestionarioDAO.buscarPorEvaluacion(idEvaluacion)).thenReturn(cuestionarios);
        when(respuestaDAO.buscarPorCuestionario(idCuestionario)).thenReturn(respuestasCandidato);
        when(resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario)).thenReturn(resultadosCompetencia);

        // Simular dependencias del 2do cuestionario
        when(gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto)).thenReturn(puesto);
        when(evaluacionDAO.findById(idEvaluacion1)).thenReturn(evaluacion1);
        when(cuestionarioDAO.buscarPorEvaluacion(idEvaluacion1)).thenReturn(cuestionarios1);
        when(respuestaDAO.buscarPorCuestionario(idCuestionario1)).thenReturn(respuestasCandidato1);
        when(resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario1)).thenReturn(resultadosCompetencia1);

        // Simular dependencias del 3er cuestionario
        when(gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto)).thenReturn(puesto);
        when(evaluacionDAO.findById(idEvaluacion2)).thenReturn(evaluacion2);
        when(cuestionarioDAO.buscarPorEvaluacion(idEvaluacion2)).thenReturn(cuestionarios2);
        when(respuestaDAO.buscarPorCuestionario(idCuestionario2)).thenReturn(respuestasCandidato2);
        when(resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario2)).thenReturn(resultadosCompetencia2);

        List<Integer> ids = List.of(idEvaluacion,idEvaluacion1,idEvaluacion2);

        OrdenDeMeritoDTO resultado = gestorDeOrdenDeMerito.generarOrdenDeMerito(codigoPuesto, ids);
        List<LineaOrdenDeMeritoDTO> lineas = resultado.getLineasRanking();

        assertThat(lineas)
            .isNotNull()
            .hasSize(3)
            .isSortedAccordingTo(Comparator.comparing(LineaOrdenDeMeritoDTO::getPuntajeFinal).reversed());
    }

    @Test
    @DisplayName("Si dos candidatos obtienen el mismo puntaje, se ordenan por apellido")
    void desempate(){

        // Objetos para el primer cuestionario
        Puesto puesto = new Puesto();
        List<Evaluacion> evaluaciones = new ArrayList<Evaluacion>();
        Usuario usuario = new Usuario();
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia = new ArrayList<PuestoCompetencia>();

        // Para el segundo
        //Puesto puesto1 = new Puesto();
        List<Evaluacion> evaluaciones1 = new ArrayList<Evaluacion>();
        Usuario usuario1 = new Usuario();
        Candidato candidato1 = new Candidato();
        Cuestionario cuestionario1 = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato1, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia1 = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato1 = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias1 = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia1 = new ArrayList<PuestoCompetencia>();

        creartodo(true,10,10,10,10,puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);
        creartodo(true,8,10,10,10,puesto,evaluaciones1,cuestionario1,usuario1,candidato1,resultadosCompetencia1,respuestasCandidato1,competencias1,puestosCompetencia1);

        // creartodo() reemplaza las competencias requeridas del puesto en cada llamada.
        // Restauramos las del primer cuestionario como las competencias comunes.
        puesto.setCompetenciasRequeridas(puestosCompetencia);

        // Los resultados del segundo y tercer cuestionario deben apuntar a esas mismas competencias.
        for (int i = 0; i < 2; i++) {
            resultadosCompetencia1.get(i).setCompetencia(competencias.get(i));
        }

        // Las respuestas siguen el orden comp1, comp2, comp1, comp2.
        for (int i = 0; i < 4; i++) {
            Competencia competenciaComun = competencias.get(i % 2);

            respuestasCandidato1.get(i).getBloquePregunta()
                    .getPregunta().getFactor().setCompetencia(competenciaComun);
        }

        asignarDependencias(puesto, evaluaciones, cuestionario, usuario, candidato, resultadosCompetencia, respuestasCandidato, competencias, puestosCompetencia);
        asignarDependencias(puesto, evaluaciones1, cuestionario1, usuario1, candidato1, resultadosCompetencia1, respuestasCandidato1, competencias1, puestosCompetencia1);

        candidato.getUsuario().setApellido("Perezlindo");
        candidato1.getUsuario().setApellido("Pinget");

        List<Integer> ids = new ArrayList<>(List.of(evaluaciones.get(0).getIdEvaluacion(), evaluaciones1.get(0).getIdEvaluacion()));

        OrdenDeMeritoDTO resultado = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), ids);
        List<LineaOrdenDeMeritoDTO> lineas = resultado.getLineasRanking();

        assertThat(lineas)
            .isNotNull()
            .hasSize(2)
            .isSortedAccordingTo(Comparator.comparing(LineaOrdenDeMeritoDTO::getApellidoCandidato).reversed());
    }

    @Test
    @DisplayName("Si un cuestionario no fue completado no va en categoria APROBADO ni NO_APROBADO")
    void cuestionariosNoCompletos(){

        EstadoCuestionario estado = EstadoCuestionario.INCOMPLETO;
        EstadoCuestionario estado1 = EstadoCuestionario.SIN_CONTESTAR;
        EstadoCuestionario estado2 = EstadoCuestionario.EN_PROCESO;
        EstadoCuestionario estado3 = EstadoCuestionario.ACTIVO;

        // Objetos para cuestionario en estado INCOMPLETO
        Puesto puesto = new Puesto();
        List<Evaluacion> evaluaciones = new ArrayList<Evaluacion>();
        Usuario usuario = new Usuario();
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = new Cuestionario("", estado, candidato, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia = new ArrayList<PuestoCompetencia>();

        // Objetos para cuestionario en estado SIN_CONTESTAR
        Puesto puesto1 = new Puesto();
        List<Evaluacion> evaluaciones1 = new ArrayList<Evaluacion>();
        Usuario usuario1 = new Usuario();
        Candidato candidato1 = new Candidato();
        Cuestionario cuestionario1 = new Cuestionario("", estado1, candidato1, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia1 = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato1 = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias1 = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia1 = new ArrayList<PuestoCompetencia>();

        // Objetos para cuestionario en estado EN_PROCESO
        Puesto puesto2 = new Puesto();
        List<Evaluacion> evaluaciones2 = new ArrayList<Evaluacion>();
        Usuario usuario2 = new Usuario();
        Candidato candidato2 = new Candidato();
        Cuestionario cuestionario2 = new Cuestionario("", estado2, candidato2, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia2 = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato2 = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias2 = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia2 = new ArrayList<PuestoCompetencia>();

        // Objetos para cuestionario en estado ACTIVO
        Puesto puesto3 = new Puesto();
        List<Evaluacion> evaluaciones3 = new ArrayList<Evaluacion>();
        Usuario usuario3 = new Usuario();
        Candidato candidato3 = new Candidato();
        Cuestionario cuestionario3 = new Cuestionario("", estado3, candidato3, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia3 = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato3 = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias3 = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia3 = new ArrayList<PuestoCompetencia>();

        // Crear relaciones
        creartodo(false,10,10,10,10,puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);
        creartodo(false,10,10,10,10,puesto1,evaluaciones1,cuestionario1,usuario1,candidato1,resultadosCompetencia1,respuestasCandidato1,competencias1,puestosCompetencia1);
        creartodo(false,10,10,10,10,puesto2,evaluaciones2,cuestionario2,usuario2,candidato2,resultadosCompetencia2,respuestasCandidato2,competencias2,puestosCompetencia2);
        creartodo(false,10,10,10,10,puesto3,evaluaciones3,cuestionario3,usuario3,candidato3,resultadosCompetencia3,respuestasCandidato3,competencias3,puestosCompetencia3);

        // Asignar dependencias para los 4 tests
        asignarDependencias(puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);
        asignarDependencias(puesto1,evaluaciones1,cuestionario1,usuario1,candidato1,resultadosCompetencia1,respuestasCandidato1,competencias1,puestosCompetencia1);
        asignarDependencias(puesto2,evaluaciones2,cuestionario2,usuario2,candidato2,resultadosCompetencia2,respuestasCandidato2,competencias2,puestosCompetencia2);
        asignarDependencias(puesto3,evaluaciones3,cuestionario3,usuario3,candidato3,resultadosCompetencia3,respuestasCandidato3,competencias3,puestosCompetencia3);

        List<Integer> ids = List.of(evaluaciones.get(0).getIdEvaluacion());
        List<Integer> ids1 = List.of(evaluaciones1.get(0).getIdEvaluacion());
        List<Integer> ids2 = List.of(evaluaciones2.get(0).getIdEvaluacion());
        List<Integer> ids3 = List.of(evaluaciones3.get(0).getIdEvaluacion());

        OrdenDeMeritoDTO resultado = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), ids);
        OrdenDeMeritoDTO resultado1 = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto1.getCodigo(), ids1);
        OrdenDeMeritoDTO resultado2 = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto2.getCodigo(), ids2);
        OrdenDeMeritoDTO resultado3 = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto3.getCodigo(), ids3);

        // Como reciben solo 1 cuestionario, deben tener 1 sola linea cada uno
        assertThat(resultado.getLineasRanking()).hasSize(1);
        assertThat(resultado1.getLineasRanking()).hasSize(1);
        assertThat(resultado2.getLineasRanking()).hasSize(1);
        assertThat(resultado3.getLineasRanking()).hasSize(1);

        // Como no tienen estado APROBADO ni NO_APROBADO, quedan con el estado del cuestionario original
        assertThat(resultado.getLineasRanking().get(0).getEstadoFinal()).isEqualTo(estado.name());
        assertThat(resultado1.getLineasRanking().get(0).getEstadoFinal()).isEqualTo(estado1.name());
        assertThat(resultado2.getLineasRanking().get(0).getEstadoFinal()).isEqualTo(estado2.name());
        assertThat(resultado3.getLineasRanking().get(0).getEstadoFinal()).isEqualTo(estado3.name());

    }

    @Test
    @DisplayName("Si alguna evaluacin no está asociada al puesto, arroja ValidacionNegocioException")
    void puestoNoAsociado(){

        // Crear objetos, puesto asociado a la evaluacion
        Puesto puesto = new Puesto();
        List<Evaluacion> evaluaciones = new ArrayList<Evaluacion>();
        Usuario usuario = new Usuario();
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia = new ArrayList<PuestoCompetencia>();

        // Asociar objetos
        creartodo(false,10,10,10,10,puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);
        
        Puesto puestoIncorrecto = new Puesto();

        // Para que sea tratado como un puesto diferente solo necesita un codigo distinto
        puestoIncorrecto.setCodigo(puesto.getCodigo()+1);

        // En este test no se usa asignarDependencias() porque genera stubs innecesarios
        when(gestorDePuestos.buscarPuestoPorCodigo(puestoIncorrecto.getCodigo())).thenReturn(puestoIncorrecto);
        when(evaluacionDAO.findById( evaluaciones.get(0).getIdEvaluacion() ))
                .thenAnswer(invocation -> Optional.of( evaluaciones.get(0) ));
        

        List<Integer> ids = new ArrayList<>(List.of(evaluaciones.get(0).getIdEvaluacion()));

        assertThrows(ValidacionNegocioException.class, () -> {
            gestorDeOrdenDeMerito.generarOrdenDeMerito(puestoIncorrecto.getCodigo(), ids);
        });
    }

    @Test
    @DisplayName("Si generarOrdenDemerito recibe una lista de ids nula o vacía, arroja ValidacionNegocioException")
    void listaInvalida(){

        Puesto puesto = new Puesto();
        puesto.setCodigo(1);

        // Solo esta dependencia es necesaria
        when(gestorDePuestos.buscarPuestoPorCodigo(puesto.getCodigo())).thenReturn(puesto);

        assertThrows(ValidacionNegocioException.class, () -> {
            gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), null);
        });

        assertThrows(ValidacionNegocioException.class, () -> {
            gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), new ArrayList<Integer>());
        });

    }

    @Test
    @DisplayName("Si obtiene el 50% del puntaje maximo en cada competencia, su ponderacion final es del 50%")
    void calcularPuntaje(){

        //Crear objetos
        Puesto puesto = new Puesto();
        List<Evaluacion> evaluaciones = new ArrayList<Evaluacion>();
        Usuario usuario = new Usuario();
        Candidato candidato = new Candidato();
        Cuestionario cuestionario = new Cuestionario("", EstadoCuestionario.COMPLETO, candidato, new Evaluacion(), 0, 0);
        List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<ResultadoCompetencia>();
        List<RespuestaCandidato> respuestasCandidato = new ArrayList<RespuestaCandidato>();
        List<Competencia> competencias = new ArrayList<Competencia>();
        List<PuestoCompetencia> puestosCompetencia = new ArrayList<PuestoCompetencia>();

        creartodo(true, 10, 10, 0, 0, puesto,evaluaciones,cuestionario,usuario,candidato,resultadosCompetencia,respuestasCandidato,competencias,puestosCompetencia);
        asignarDependencias(puesto, evaluaciones, cuestionario, usuario, candidato, resultadosCompetencia, respuestasCandidato, competencias, puestosCompetencia);

        List<Integer> ids = new ArrayList<>(List.of(evaluaciones.get(0).getIdEvaluacion()));

        OrdenDeMeritoDTO resultado = gestorDeOrdenDeMerito.generarOrdenDeMerito(puesto.getCodigo(), ids);
        // Como recibio solo 1 evaluacion con solo 1 cuestionario, tiene solo 1 linea
        assertThat(resultado.getLineasRanking()).hasSize(1);

        Double puntaje = resultado.getLineasRanking().get(0).getPuntajeFinal();
        assertThat(puntaje).isEqualTo(50.0);
        
    }
}
