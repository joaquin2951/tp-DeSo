"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { formatearFecha } from "@/lib/formato";
import { RUTAS } from "@/lib/rutas";
import { buscarCandidatosEvaluados, buscarFuncionesEvaluadas } from "@/servicios/reportes";
import type { CandidatoEvaluadoDTO, FuncionEvaluadaDTO } from "@/tipos/api";

/**
 * Emitir reporte comparativo, primera parte: buscar la función, elegirla y elegir uno de sus candidatos
 * evaluados. El reporte se ve en /consultor/reportes/{idCuestionario}.
 */
export function PantallaReporteComparativo() {
  const [nombre, setNombre] = useState("");
  const [empresa, setEmpresa] = useState("");
  const [funciones, setFunciones] = useState<FuncionEvaluadaDTO[] | null>(null);
  const [buscando, setBuscando] = useState(false);
  const [elegida, setElegida] = useState<FuncionEvaluadaDTO | null>(null);
  const [candidatos, setCandidatos] = useState<CandidatoEvaluadoDTO[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const panelCandidatos = useRef<HTMLElement>(null);
  const filtrosAplicados = useRef<{ nombre?: string; empresa?: string }>({});

  useEffect(() => {
    buscarFuncionesEvaluadas(filtrosAplicados.current)
      .then(setFunciones)
      .catch((e) => {
        setError(mensajeDeError(e));
        setFunciones([]);
      });
  }, []);

  useLayoutEffect(() => {
    return () => setError(null);
  }, []);

  async function buscar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setError(null);
    setElegida(null);
    setCandidatos(null);
    filtrosAplicados.current = { nombre, empresa };
    setBuscando(true);
    try {
      setFunciones(await buscarFuncionesEvaluadas(filtrosAplicados.current));
    } catch (err) {
      setError(mensajeDeError(err));
      setFunciones([]);
    } finally {
      setBuscando(false);
    }
  }

  async function elegir(funcion: FuncionEvaluadaDTO) {
    setError(null);
    setElegida(funcion);
    setCandidatos(null);
    try {
      setCandidatos(await buscarCandidatosEvaluados(funcion.codigo));
      panelCandidatos.current?.scrollIntoView({ behavior: "smooth", block: "start" });
    } catch (err) {
      setError(mensajeDeError(err));
      setCandidatos([]);
    }
  }

  return (
    <div className="pagina">
      <div>
        <h1 className="titulo">Reporte Comparativo</h1>
        <p className="subtitulo">
          Elija la función y el candidato para comparar lo que requiere la función con lo que obtuvo el candidato.
          Solo aparecen las funciones con candidatos que completaron el cuestionario.
        </p>
      </div>

      <form className="panel panel-ancho" onSubmit={buscar} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Filtros de Búsqueda</h2>
        <div className="filtros filtros-dos">
          <CampoTexto etiqueta="Nombre de la función" placeholder="Ingrese un nombre o parte de él"
                      value={nombre} onChange={(e) => setNombre(e.target.value)} />
          <CampoTexto etiqueta="Empresa" placeholder="Ingrese una empresa"
                      value={empresa} onChange={(e) => setEmpresa(e.target.value)} />
          <div className="filtros-acciones">
            <button type="submit" className="btn btn-secundario" disabled={buscando}>Buscar</button>
          </div>
        </div>
      </form>

      {error && <Alerta mensaje={error} onCerrar={() => setError(null)} />}

      <section aria-labelledby="titulo-funciones" aria-busy={buscando}>
        <h2 id="titulo-funciones" className="titulo-seccion">
          FUNCIONES CON CANDIDATOS EVALUADOS{funciones ? ` (${funciones.length})` : ""}
        </h2>
        {funciones === null ? (
          <Cargando texto="Buscando funciones…" />
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th scope="col">Función</th>
                  <th scope="col">Empresa</th>
                  <th scope="col" className="celda-numero">Candidatos evaluados</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {funciones.length === 0 ? (
                  <tr><td colSpan={4} className="tabla-vacia">No hay funciones con candidatos evaluados para esos filtros.</td></tr>
                ) : (
                  funciones.map((f) => (
                    <tr key={f.codigo} className={elegida?.codigo === f.codigo ? "fila-seleccionada" : undefined}>
                      <td className="celda-destacada">{f.nombre}</td>
                      <td>{f.nombreEmpresa}</td>
                      <td className="celda-numero">{f.cantidadCandidatosEvaluados}</td>
                      <td className="celda-acciones">
                        <button type="button" className="btn btn-chico btn-cancelar"
                                aria-pressed={elegida?.codigo === f.codigo}
                                aria-label={`Ver candidatos de ${f.nombre}`} onClick={() => elegir(f)}>
                          Ver candidatos
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {elegida && (
        <section ref={panelCandidatos} aria-labelledby="titulo-candidatos" className="seccion-desplazable">
          <h2 id="titulo-candidatos" className="titulo-seccion">
            CANDIDATOS EVALUADOS — {elegida.nombre.toUpperCase()} ({elegida.nombreEmpresa})
          </h2>
          {candidatos === null ? (
            <Cargando texto="Buscando candidatos…" />
          ) : (
            <div className="tabla-contenedor">
              <table className="tabla">
                <thead>
                  <tr>
                    <th scope="col">Apellido</th>
                    <th scope="col">Nombre</th>
                    <th scope="col">Documento</th>
                    <th scope="col" className="celda-numero">Nro. candidato</th>
                    <th scope="col">Finalizó</th>
                    <th scope="col"><span className="solo-lectores">Acciones</span></th>
                  </tr>
                </thead>
                <tbody>
                  {candidatos.length === 0 ? (
                    <tr><td colSpan={6} className="tabla-vacia">La función no tiene candidatos evaluados.</td></tr>
                  ) : (
                    candidatos.map((c) => (
                      <tr key={c.idCuestionario}>
                        <td className="celda-destacada">{c.apellido}</td>
                        <td>{c.nombre}</td>
                        <td>{c.tipoDocumento} {c.nroDocumento}</td>
                        <td className="celda-numero">{c.nroCandidato}</td>
                        <td>{formatearFecha(c.fechaFinalizacion)}</td>
                        <td className="celda-acciones">
                          <Link href={`${RUTAS.reporteComparativo}/${c.idCuestionario}`}
                                className="btn btn-chico btn-primario"
                                aria-label={`Ver el reporte de ${c.apellido}, ${c.nombre}`}>
                            Ver reporte
                          </Link>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </div>
  );
}
