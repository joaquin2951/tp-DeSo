"use client";

import { useEffect, useLayoutEffect, useState } from "react";
import type { CandidatoDTO, ClavesCandidatoDTO, PuestoDTO } from "@/tipos/api";
import { mensajeDeError } from "@/lib/api";
import { buscarCandidatosParaEvaluar } from "@/servicios/evaluaciones";
import { IndicadorDePasos } from "./IndicadorDePasos";
import { PasoCandidatos, type Busqueda } from "./PasoCandidatos";
import { PasoFuncion } from "./PasoFuncion";
import { PasoClaves } from "./PasoClaves";
import { EvaluacionGuardada } from "./EvaluacionGuardada";

type Paso = 1 | 2 | 3 | "guardada";

const BUSQUEDA_INICIAL: Busqueda = { nombre: "", apellido: "", nroCandidato: "", resultados: null, error: null };

/**
 * CU25 - Evaluar candidatos, como asistente de 3 pasos (las 3 pantallas de JavaFX):
 *   1. Búsqueda de candidatos: se arma la lista de candidatos a evaluar.
 *   2. Función a evaluar: se elige el puesto y se ven sus competencias.
 *   3. Candidatos a evaluar: las claves generadas; al Finalizar se guarda la evaluación.
 * Lo elegido vive acá (no en cada paso), para poder ir y volver entre pasos sin perderlo.
 */
export function AsistenteEvaluacion() {
  const [paso, setPaso] = useState<Paso>(1);
  const [busqueda, setBusqueda] = useState<Busqueda>(BUSQUEDA_INICIAL);
  const [elegidos, setElegidos] = useState<CandidatoDTO[]>([]);
  const [funcion, setFuncion] = useState<PuestoDTO | null>(null);
  const [claves, setClaves] = useState<ClavesCandidatoDTO[]>([]);

  // Al entrar: todos los candidatos activos (como el Buscar sin filtros de JavaFX)
  useEffect(() => {
    buscarCandidatosParaEvaluar()
      .then((resultados) => setBusqueda((b) => (b.resultados === null ? { ...b, resultados } : b)))
      .catch((e) => setBusqueda((b) => ({ ...b, resultados: [], error: mensajeDeError(e) })));
  }, []);

  // Next 16 conserva la pantalla al navegar a otra (Activity): al salir, el asistente vuelve a empezar
  useLayoutEffect(() => {
    return () => {
      setPaso(1);
      setBusqueda(BUSQUEDA_INICIAL);
      setElegidos([]);
      setFuncion(null);
      setClaves([]);
    };
  }, []);

  function reiniciar() {
    setPaso(1);
    setBusqueda(BUSQUEDA_INICIAL);
    setElegidos([]);
    setFuncion(null);
    setClaves([]);
  }

  function evaluarOtros() {
    reiniciar();
    buscarCandidatosParaEvaluar()
      .then((resultados) => setBusqueda((b) => ({ ...b, resultados })))
      .catch((e) => setBusqueda((b) => ({ ...b, resultados: [], error: mensajeDeError(e) })));
  }

  const legajos = elegidos.map((c) => c.legajo);

  return (
    <div className="pagina">
      <div>
        <h1 className="titulo">Evaluar Candidatos</h1>
        <p className="subtitulo">
          Arme la lista de candidatos, elija la función a evaluar y genere las claves de acceso a los cuestionarios.
        </p>
      </div>

      <IndicadorDePasos actual={paso === "guardada" ? 4 : paso} />

      {paso === 1 && (
        <PasoCandidatos busqueda={busqueda} onBusqueda={setBusqueda}
                        elegidos={elegidos} onElegidos={setElegidos}
                        onSiguiente={() => setPaso(2)} />
      )}
      {paso === 2 && (
        <PasoFuncion legajos={legajos} funcion={funcion} onFuncion={setFuncion}
                     onVolver={() => setPaso(1)}
                     onSiguiente={(generadas) => { setClaves(generadas); setPaso(3); }} />
      )}
      {paso === 3 && funcion && (
        <PasoClaves funcion={funcion} claves={claves} legajos={legajos} onClaves={setClaves}
                    onVolver={() => setPaso(2)} onCancelar={evaluarOtros}
                    onGuardada={() => setPaso("guardada")} />
      )}
      {paso === "guardada" && funcion && (
        <EvaluacionGuardada funcion={funcion} claves={claves} onEvaluarOtros={evaluarOtros} />
      )}
    </div>
  );
}
