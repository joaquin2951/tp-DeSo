"use client";

import { useState } from "react";
import { ModalConfirmacion } from "@/componentes/ModalConfirmacion";
import { mensajeDeError } from "@/lib/api";
import { generarClaves, guardarEvaluacion } from "@/servicios/evaluaciones";
import type { ClavesCandidatoDTO, PuestoDTO } from "@/tipos/api";
import { TablaDeClaves } from "./TablaDeClaves";

interface Props {
  funcion: PuestoDTO;
  claves: ClavesCandidatoDTO[];
  legajos: number[];
  onClaves(claves: ClavesCandidatoDTO[]): void;
  onVolver(): void;
  onCancelar(): void;
  onGuardada(): void;
}

/** Paso 3 (PantallaCandidatosAEvaluar.fxml): revisar las claves y guardar la evaluación. */
export function PasoClaves({ funcion, claves, legajos, onClaves, onVolver, onCancelar, onGuardada }: Props) {
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [confirmarCancelar, setConfirmarCancelar] = useState(false);

  // Las claves se generan sin guardar: si otra evaluación usó alguna mientras tanto, se pueden generar de nuevo
  const claveEnUso = !!error && error.includes("Vuelva a generar las claves");

  async function finalizar() {
    setError(null);
    setGuardando(true);
    try {
      await guardarEvaluacion({ codigoPuesto: funcion.codigo, claves });
      onGuardada();
    } catch (e) {
      setError(mensajeDeError(e));
      setGuardando(false);
    }
  }

  async function regenerar() {
    setError(null);
    setGuardando(true);
    try {
      onClaves(await generarClaves(legajos));
    } catch (e) {
      setError(mensajeDeError(e));
    } finally {
      setGuardando(false);
    }
  }

  return (
    <>
      <section className="panel panel-ancho" aria-labelledby="titulo-claves">
        <h2 id="titulo-claves" className="panel-titulo">Candidatos a Evaluar</h2>
        <p className="texto-ayuda">
          Lista final de candidatos y sus claves de acceso. Las claves se guardan al presionar Finalizar.
        </p>
        <dl className="datos-reporte">
          <div><dt>Puesto</dt><dd>{funcion.nombre}</dd></div>
          <div><dt>Empresa</dt><dd>{funcion.nombreEmpresa}</dd></div>
        </dl>
      </section>

      <section aria-labelledby="titulo-tabla-claves">
        <h2 id="titulo-tabla-claves" className="titulo-seccion">CANDIDATOS A EVALUAR ({claves.length})</h2>
        <TablaDeClaves claves={claves} />
      </section>

      {error && (
        <div className="alerta alerta-error" role="alert">
          <span>{error}</span>
          {claveEnUso && (
            <button type="button" className="btn btn-chico btn-secundario" onClick={regenerar} disabled={guardando}>
              Generar claves nuevas
            </button>
          )}
        </div>
      )}

      <div className="acciones acciones-entre">
        <button type="button" className="btn btn-cancelar" onClick={onVolver} disabled={guardando}>❮ Volver</button>
        <div className="acciones-grupo">
          <button type="button" className="btn btn-peligro-borde" onClick={() => setConfirmarCancelar(true)}
                  disabled={guardando}>
            ❌ Cancelar
          </button>
          <button type="button" className="btn btn-primario" onClick={finalizar} disabled={guardando}>
            {guardando ? "Guardando…" : "✔ Finalizar"}
          </button>
        </div>
      </div>

      <ModalConfirmacion abierto={confirmarCancelar} titulo="Cancelar evaluación"
                         mensaje="No se guardará la evaluación y se perderán los candidatos elegidos. ¿Desea cancelar?"
                         textoConfirmar="Sí, cancelar" peligroso
                         onConfirmar={() => { setConfirmarCancelar(false); onCancelar(); }}
                         onCancelar={() => setConfirmarCancelar(false)} />
    </>
  );
}
