package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IConfiguracionDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IRegistroEjecucionProcesoDAO;
import com.prueba.pruebatp.domain.ConfiguracionSistema;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.RegistroEjecucionProceso;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Finalizar cuestionarios. El actor es el Sistema: lo dispara periódicamente PlanificadorDeProcesos.
 */
@Service
public class GestorDeFinalizacionCuestionarios {

    public static final String NOMBRE_PROCESO = "Finalizar cuestionarios";

    /** Cuántos cuestionarios cambiaron de estado en una ejecución. */
    public record ResultadoFinalizacion(int incompletos, int sinContestar) {
        @Override
        public String toString() {
            return incompletos + " cuestionario(s) pasaron a INCOMPLETO y " + sinContestar
                    + " a SIN_CONTESTAR";
        }
    }

    private final ICuestionarioDAO cuestionarioDAO;
    private final IConfiguracionDAO configuracionDAO;
    private final IRegistroEjecucionProcesoDAO registroEjecucionDAO;

    @Autowired
    public GestorDeFinalizacionCuestionarios(ICuestionarioDAO cuestionarioDAO,
                                             IConfiguracionDAO configuracionDAO,
                                             IRegistroEjecucionProcesoDAO registroEjecucionDAO) {
        this.cuestionarioDAO = cuestionarioDAO;
        this.configuracionDAO = configuracionDAO;
        this.registroEjecucionDAO = registroEjecucionDAO;
    }

    /**
     * Cierra los cuestionarios vencidos. Cuándo vence cada uno y a qué estado pasa lo decide su estado
     * EN_PROCESO pasa a INCOMPLETO y ACTIVO a SIN_CONTESTAR.
     */
    @Transactional
    public ResultadoFinalizacion finalizarCuestionariosVencidos() {
        ConfiguracionSistema configuracion = configuracionDAO.obtener();
        LocalDateTime ahora = LocalDateTime.now();

        // EN_PROCESO que superaron el tiempo máximo para completarse -> INCOMPLETO
        int incompletos = cerrarVencidos(cuestionarioDAO.buscarVencidos(), configuracion, ahora);
        // ACTIVO (sin iniciar) que superaron el tiempo máximo permitido en ese estado -> SIN_CONTESTAR
        int sinContestar = cerrarVencidos(cuestionarioDAO.buscarSinContestar(), configuracion, ahora);

        return new ResultadoFinalizacion(incompletos, sinContestar);
    }

    private int cerrarVencidos(List<Cuestionario> candidatos, ConfiguracionSistema configuracion,
                               LocalDateTime ahora) {
        int cerrados = 0;
        for (Cuestionario c : candidatos) {
            if (c.vencerSiCorresponde(configuracion, ahora)) {
                cuestionarioDAO.modificar(c);
                cerrados++;
            }
        }
        return cerrados;
    }

    /**
     * Registro de ejecucion. Lo pusimos en su propia transacción para que el INICIO quede
     * grabado aunque el procesamiento falle
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarEjecucion(String accion, String detalle) {
        registroEjecucionDAO.guardar(new RegistroEjecucionProceso(NOMBRE_PROCESO, accion, detalle));
    }
}
