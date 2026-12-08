"use client";

import { useState, type FormEvent, type ReactNode } from "react";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { buscarCandidatosParaEvaluar, candidatosConCuestionarioActivo } from "@/servicios/evaluaciones";
import type { CandidatoDTO } from "@/tipos/api";
import { MSG025_01, MSG025_02, nombreCandidato } from "./mensajes";

/** Filtros y resultados de la búsqueda: los guarda el asistente para que no se pierdan al volver a este paso. */
export interface Busqueda {
  nombre: string;
  apellido: string;
  nroCandidato: string;
  resultados: CandidatoDTO[] | null;
  error: string | null;
}

interface Props {
  busqueda: Busqueda;
  onBusqueda(actualizar: (b: Busqueda) => Busqueda): void;
  elegidos: CandidatoDTO[];
  onElegidos(actualizar: (c: CandidatoDTO[]) => CandidatoDTO[]): void;
  onSiguiente(): void;
}

/** Paso 1 (PantallaBusquedaCandidato.fxml): buscar candidatos y armar la lista de candidatos a evaluar. */
export function PasoCandidatos({ busqueda, onBusqueda, elegidos, onElegidos, onSiguiente }: Props) {
  const [buscando, setBuscando] = useState(false);
  const [verificando, setVerificando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [detalle, setDetalle] = useState<string[]>([]);
  // legajos que tienen un cuestionario activo: se marcan en la lista para quitarlos
  const [conCuestionario, setConCuestionario] = useState<Set<number>>(new Set());

  const elegidosPorLegajo = new Set(elegidos.map((c) => c.legajo));
  const pendientes = (busqueda.resultados ?? []).filter((c) => !elegidosPorLegajo.has(c.legajo));

  function limpiarAvisos() {
    setError(null);
    setDetalle([]);
  }

  async function buscar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const { nombre, apellido, nroCandidato } = busqueda;
    onBusqueda((b) => ({ ...b, error: null }));
    setBuscando(true);
    try {
      const resultados = await buscarCandidatosParaEvaluar({ nombre, apellido, nroCandidato });
      onBusqueda((b) => ({ ...b, resultados }));
    } catch (err) {
      onBusqueda((b) => ({ ...b, resultados: [], error: mensajeDeError(err) }));
    } finally {
      setBuscando(false);
    }
  }

  function agregar(candidatos: CandidatoDTO[]) {
    limpiarAvisos();
    onElegidos((actuales) => [...actuales, ...candidatos.filter((c) => !actuales.some((a) => a.legajo === c.legajo))]);
  }

  function quitar(legajo: number | null) {
    limpiarAvisos();
    onElegidos((actuales) => (legajo === null ? [] : actuales.filter((c) => c.legajo !== legajo)));
    setConCuestionario((previos) => {
      if (legajo === null) return new Set();
      const nuevos = new Set(previos);
      nuevos.delete(legajo);
      return nuevos;
    });
  }

  async function siguiente() {
    limpiarAvisos();
    if (elegidos.length === 0) {
      setError(MSG025_01);
      return;
    }
    setVerificando(true);
    try {
      const conActivo = await candidatosConCuestionarioActivo(elegidos.map((c) => c.legajo));
      if (conActivo.length > 0) {
        // la API devuelve solo los legajos: los nombres salen de la lista
        const legajos = new Set(conActivo.map((c) => c.legajo));
        setConCuestionario(legajos);
        setError(MSG025_02);
        setDetalle(elegidos.filter((c) => legajos.has(c.legajo)).map(nombreCandidato));
        return;
      }
      onSiguiente();
    } catch (err) {
      setError(mensajeDeError(err));
    } finally {
      setVerificando(false);
    }
  }

  return (
    <>
      <form className="panel panel-ancho" onSubmit={buscar} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Búsqueda de Candidatos</h2>
        <p className="texto-ayuda">
          Filtre, seleccione y agregue candidatos a la lista de evaluación. Sin filtros se listan todos los
          candidatos activos.
        </p>
        <div className="filtros filtros-candidatos">
          <CampoTexto etiqueta="Nombre" placeholder="Ingrese un nombre" value={busqueda.nombre}
                      onChange={(e) => { const nombre = e.target.value; onBusqueda((b) => ({ ...b, nombre })); }} />
          <CampoTexto etiqueta="Apellido" placeholder="Ingrese un apellido" value={busqueda.apellido}
                      onChange={(e) => { const apellido = e.target.value; onBusqueda((b) => ({ ...b, apellido })); }} />
          <CampoTexto etiqueta="Número de candidato" placeholder="Ingrese nro de candidato" inputMode="numeric"
                      value={busqueda.nroCandidato}
                      onChange={(e) => {
                        const nroCandidato = e.target.value.replace(/\D/g, "");
                        onBusqueda((b) => ({ ...b, nroCandidato }));
                      }} />
          <div className="filtros-acciones">
            <button type="submit" className="btn btn-secundario" disabled={buscando}>Buscar</button>
          </div>
        </div>
      </form>

      {busqueda.error && (
        <Alerta mensaje={busqueda.error} onCerrar={() => onBusqueda((b) => ({ ...b, error: null }))} />
      )}

      <section aria-labelledby="titulo-resultados" aria-busy={buscando}>
        <div className="encabezado-seccion">
          <h2 id="titulo-resultados" className="titulo-seccion">
            RESULTADOS DE BÚSQUEDA{busqueda.resultados ? ` (${busqueda.resultados.length})` : ""}
          </h2>
          <button type="button" className="btn btn-chico btn-cancelar" disabled={pendientes.length === 0}
                  onClick={() => agregar(pendientes)}>
            ➕ Agregar todos
          </button>
        </div>
        {busqueda.resultados === null ? (
          <Cargando texto="Buscando candidatos…" />
        ) : (
          <TablaCandidatos candidatos={busqueda.resultados} vacia="No se encontraron candidatos con esos filtros."
                           accion={(c) => elegidosPorLegajo.has(c.legajo) ? (
                             <span className="celda-secundaria">Agregado</span>
                           ) : (
                             <button type="button" className="btn btn-chico btn-cancelar"
                                     aria-label={`Agregar a ${c.apellido}, ${c.nombre}`} onClick={() => agregar([c])}>
                               ➕ Agregar
                             </button>
                           )} />
        )}
      </section>

      <section aria-labelledby="titulo-elegidos">
        <div className="encabezado-seccion">
          <h2 id="titulo-elegidos" className="titulo-seccion">CANDIDATOS A EVALUAR ({elegidos.length})</h2>
          <button type="button" className="btn btn-chico btn-peligro-borde" disabled={elegidos.length === 0}
                  onClick={() => quitar(null)}>
            ➖ Quitar todos
          </button>
        </div>
        <TablaCandidatos candidatos={elegidos} vacia="Todavía no agregó candidatos."
                         marcados={conCuestionario}
                         accion={(c) => (
                           <button type="button" className="btn btn-chico btn-peligro-borde"
                                   aria-label={`Quitar a ${c.apellido}, ${c.nombre}`} onClick={() => quitar(c.legajo)}>
                             ➖ Quitar
                           </button>
                         )} />
      </section>

      {error && (
        <div className="alerta alerta-error" role="alert">
          <div>
            <span>{error}</span>
            {detalle.length > 0 && (
              <ul className="lista-detalle">{detalle.map((d) => <li key={d}>{d}</li>)}</ul>
            )}
          </div>
          <button type="button" className="alerta-cerrar" onClick={limpiarAvisos} aria-label="Cerrar mensaje">×</button>
        </div>
      )}

      <div className="acciones">
        <button type="button" className="btn btn-primario" onClick={siguiente} disabled={verificando}>
          {verificando ? "Verificando…" : "Siguiente ➔"}
        </button>
      </div>
    </>
  );
}

function TablaCandidatos({ candidatos, vacia, accion, marcados }: {
  candidatos: CandidatoDTO[];
  vacia: string;
  accion(c: CandidatoDTO): ReactNode;
  marcados?: Set<number>;
}) {
  return (
    <div className="tabla-contenedor">
      <table className="tabla">
        <thead>
          <tr>
            <th scope="col">Apellido</th>
            <th scope="col">Nombre</th>
            <th scope="col" className="celda-numero">Número de candidato</th>
            <th scope="col"><span className="solo-lectores">Acciones</span></th>
          </tr>
        </thead>
        <tbody>
          {candidatos.length === 0 ? (
            <tr><td colSpan={4} className="tabla-vacia">{vacia}</td></tr>
          ) : (
            candidatos.map((c) => (
              <tr key={c.legajo} className={marcados?.has(c.legajo) ? "fila-con-problema" : undefined}>
                <td className="celda-destacada">
                  {c.apellido}
                  {marcados?.has(c.legajo) && <span className="etiqueta-problema">Cuestionario activo</span>}
                </td>
                <td>{c.nombre}</td>
                <td className="celda-numero">{c.legajo}</td>
                <td className="celda-acciones">{accion(c)}</td>
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}
