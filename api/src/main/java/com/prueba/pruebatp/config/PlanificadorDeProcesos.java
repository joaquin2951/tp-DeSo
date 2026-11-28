package com.prueba.pruebatp.config;

import com.prueba.pruebatp.services.GestorDeFinalizacionCuestionarios;
import com.prueba.pruebatp.services.GestorDeFinalizacionCuestionarios.ResultadoFinalizacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Procesos que ejecuta el Sistema en forma periódica.
 * La frecuencia se configura en application.properties (app.proceso.finalizar-cuestionarios.*), donde
 * también se puede apagar el proceso con app.proceso.finalizar-cuestionarios.habilitado=false.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.proceso.finalizar-cuestionarios.habilitado", havingValue = "true",
        matchIfMissing = true)
public class PlanificadorDeProcesos {

    private static final Logger log = LoggerFactory.getLogger(PlanificadorDeProcesos.class);

    private final GestorDeFinalizacionCuestionarios gestorDeFinalizacion;

    @Autowired
    public PlanificadorDeProcesos(GestorDeFinalizacionCuestionarios gestorDeFinalizacion) {
        this.gestorDeFinalizacion = gestorDeFinalizacion;
    }

    // la primera ejecución espera a que termine la carga de datos iniciales; después se repite cada intervalo
    @Scheduled(initialDelayString = "${app.proceso.finalizar-cuestionarios.demora-inicial-ms:15000}",
               fixedDelayString = "${app.proceso.finalizar-cuestionarios.intervalo-ms:300000}")
    public void ejecutarFinalizarCuestionarios() {
        try {
            gestorDeFinalizacion.registrarEjecucion("INICIO", null);
            ResultadoFinalizacion resultado = gestorDeFinalizacion.finalizarCuestionariosVencidos();
            gestorDeFinalizacion.registrarEjecucion("FIN", resultado.toString());
            log.info("{}: {}", GestorDeFinalizacionCuestionarios.NOMBRE_PROCESO, resultado);
        } catch (Exception e) {
            log.error("Falló la ejecución de {}", GestorDeFinalizacionCuestionarios.NOMBRE_PROCESO, e);
            try {
                gestorDeFinalizacion.registrarEjecucion("FIN", "ERROR: " + e.getMessage());
            } catch (Exception ignorada) {
                // si tampoco se puede registrar (por ejemplo, la base no responde) queda solo en el log
            }
        }
    }
}
