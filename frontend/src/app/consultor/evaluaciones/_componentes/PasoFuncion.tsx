"use client";

import { useEffect, useState } from "react";
import { Alerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { formatearPuntaje } from "@/lib/formato";
import { competenciasNoEvaluables, generarClaves, obtenerFunciones, seleccionarFuncion } from "@/servicios/evaluaciones";
import type { ClavesCandidatoDTO, PuestoDTO } from "@/tipos/api";
import { MSG025_04, msg025_03 } from "./mensajes";

interface Props {
  legajos: number[];
  funcion: PuestoDTO | null;
  onFuncion(funcion: PuestoDTO | null): void;
  onVolver(): void;
  onSiguiente(claves: ClavesCandidatoDTO[]): void;
}

/** Paso 2 (PantallaEvaluacionCandidato.fxml): elegir la función a evaluar y ver sus competencias. */
export function PasoFuncion({ legajos, funcion, onFuncion, onVolver, onSiguiente }: Props) {
  const [funciones, setFunciones] = useState<PuestoDTO[] | null>(null);
  const [cargandoFuncion, setCargandoFuncion] = useState(false);
  const [avanzando, setAvanzando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    obtenerFunciones()
      .then(setFunciones)
      .catch((e) => {
        setError(mensajeDeError(e));
        setFunciones([]);
      });
  }, []);

  async function elegir(valor: string) {
    setError(null);
    if (!valor) {
      onFuncion(null);
      return;
    }
    setCargandoFuncion(true);
    try {
      onFuncion(await seleccionarFuncion(Number(valor))); // datos frescos: competencias y mínimos actuales
    } catch (e) {
      onFuncion(null);
      setError(mensajeDeError(e));
    } finally {
      setCargandoFuncion(false);
    }
  }

  async function siguiente() {
    setError(null);
    if (!funcion) {
      setError(MSG025_04);
      return;
    }
    setAvanzando(true);
    try {
      const noEvaluables = await competenciasNoEvaluables(funcion.codigo);
      if (noEvaluables.length > 0) {
        setError(msg025_03(noEvaluables.map((c) => c.nombre)));
        return;
      }
      onSiguiente(await generarClaves(legajos));
    } catch (e) {
      setError(mensajeDeError(e));
    } finally {
      setAvanzando(false);
    }
  }

  return (
    <>
      <section className="panel panel-ancho" aria-labelledby="titulo-funcion">
        <h2 id="titulo-funcion" className="panel-titulo">Evaluación de Candidatos</h2>
        <p className="texto-ayuda">Seleccione la función a evaluar y revise las competencias que se van a medir.</p>
        {funciones === null ? (
          <Cargando texto="Buscando funciones…" />
        ) : (
          <div className="campo campo-funcion">
            <label htmlFor="funcion" className="campo-etiqueta">Función a evaluar</label>
            <select id="funcion" className="campo-input" value={funcion?.codigo ?? ""}
                    onChange={(e) => elegir(e.target.value)} disabled={cargandoFuncion}>
              <option value="">Seleccione una función</option>
              {funciones.map((f) => (
                <option key={f.codigo} value={f.codigo}>{f.nombre} — {f.nombreEmpresa}</option>
              ))}
            </select>
          </div>
        )}
      </section>

      <section aria-labelledby="titulo-competencias" aria-busy={cargandoFuncion}>
        <h2 id="titulo-competencias" className="titulo-seccion">COMPETENCIAS DE LA FUNCIÓN</h2>
        {cargandoFuncion ? (
          <Cargando texto="Buscando competencias…" />
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th scope="col">Competencia</th>
                  <th scope="col" className="celda-numero">Puntaje mínimo</th>
                </tr>
              </thead>
              <tbody>
                {!funcion ? (
                  <tr><td colSpan={2} className="tabla-vacia">Seleccione una función para ver sus competencias.</td></tr>
                ) : funcion.competencias.length === 0 ? (
                  <tr><td colSpan={2} className="tabla-vacia">La función no tiene competencias.</td></tr>
                ) : (
                  funcion.competencias.map((c) => (
                    <tr key={c.codigoCompetencia}>
                      <td className="celda-destacada">{c.nombreCompetencia}</td>
                      <td className="celda-numero">{formatearPuntaje(c.puntajeMinimo)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {error && <Alerta mensaje={error} onCerrar={() => setError(null)} />}

      <div className="acciones acciones-entre">
        <button type="button" className="btn btn-cancelar" onClick={onVolver}>❮ Volver</button>
        <button type="button" className="btn btn-primario" onClick={siguiente} disabled={avanzando || cargandoFuncion}>
          {avanzando ? "Generando claves…" : "Siguiente ➔"}
        </button>
      </div>
    </>
  );
}
