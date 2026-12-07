"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { Alerta, type TipoAlerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { ModalConfirmacion } from "@/componentes/ModalConfirmacion";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { buscarCompetencias } from "@/servicios/competencias";
import {
  bajaPregunta, buscarFactoresDeCompetencia, buscarPreguntas, type FactorDeCompetencia, type FiltrosPregunta,
} from "@/servicios/preguntas";
import type { CompetenciaDTO, PreguntaDTO } from "@/tipos/api";

const MSG020_06 = "Debe ingresar al menos un criterio de búsqueda.";

/** Gestionar preguntas */
export function PantallaBusquedaPregunta() {
  const [competencia, setCompetencia] = useState("");
  const [factor, setFactor] = useState("");
  const [nombre, setNombre] = useState("");

  const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
  const [factores, setFactores] = useState<FactorDeCompetencia[]>([]);
  // null = todavía no se buscó (la API pide al menos un criterio)
  const [preguntas, setPreguntas] = useState<PreguntaDTO[] | null>(null);
  const [buscando, setBuscando] = useState(false);
  const [mensaje, setMensaje] = useState<{ tipo: TipoAlerta; texto: string } | null>(null);
  const [aEliminar, setAEliminar] = useState<PreguntaDTO | null>(null);

  // última búsqueda: se repite al volver del formulario
  const filtrosAplicados = useRef<FiltrosPregunta | null>(null);

  useEffect(() => {
    buscarCompetencias()
      .then(setCompetencias)
      .catch((e) => setMensaje({ tipo: "error", texto: mensajeDeError(e) }));
    if (filtrosAplicados.current) {
      buscarPreguntas(filtrosAplicados.current)
        .then(setPreguntas)
        .catch((e) => setMensaje({ tipo: "error", texto: mensajeDeError(e) }));
    }
  }, []);

  useLayoutEffect(() => {
    return () => setMensaje(null);
  }, []);

  async function elegirCompetencia(valor: string) {
    setCompetencia(valor);
    setFactor("");
    setFactores([]);
    if (!valor) return;
    try {
      setFactores(await buscarFactoresDeCompetencia(Number(valor)));
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
    }
  }

  async function buscar(filtros: FiltrosPregunta) {
    filtrosAplicados.current = filtros;
    setBuscando(true);
    try {
      setPreguntas(await buscarPreguntas(filtros));
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
      setPreguntas([]);
    } finally {
      setBuscando(false);
    }
  }

  function enviarFiltros(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!competencia && !factor && nombre.trim() === "") {
      setMensaje({ tipo: "error", texto: MSG020_06 });
      return;
    }
    setMensaje(null);
    void buscar({
      competencia: competencia ? Number(competencia) : undefined,
      factor: factor ? Number(factor) : undefined,
      nombre: nombre.trim(),
    });
  }

  function limpiarFiltros() {
    setCompetencia("");
    setFactor("");
    setFactores([]);
    setNombre("");
    setMensaje(null);
    setPreguntas(null);
    filtrosAplicados.current = null;
  }

  async function confirmarBaja() {
    if (!aEliminar) return;
    const pregunta = aEliminar;
    setAEliminar(null);
    try {
      await bajaPregunta(pregunta.idPregunta);
      setMensaje({ tipo: "exito", texto: `Los datos de la pregunta ${pregunta.nombre} han sido eliminados del sistema.` });
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
    }
    if (filtrosAplicados.current) await buscar(filtrosAplicados.current);
  }

  return (
    <div className="pagina">
      <div className="encabezado-pagina">
        <div>
          <h1 className="titulo">Gestionar Preguntas</h1>
          <p className="subtitulo">Filtre y seleccione una pregunta para modificarla o eliminarla, o dé de alta una nueva.</p>
        </div>
        <Link href={`${RUTAS.preguntas}/nuevo`} className="btn btn-primario">＋ Nuevo</Link>
      </div>

      <form className="panel panel-ancho" onSubmit={enviarFiltros} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Filtros de Búsqueda</h2>
        <p className="texto-ayuda">Complete al menos un criterio.</p>
        <div className="filtros filtros-preguntas">
          <div className="campo">
            <label htmlFor="filtro-competencia" className="campo-etiqueta">Competencia</label>
            <select id="filtro-competencia" className="campo-input" value={competencia}
                    onChange={(e) => elegirCompetencia(e.target.value)}>
              <option value="">Todas</option>
              {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
            </select>
          </div>
          <div className="campo">
            <label htmlFor="filtro-factor" className="campo-etiqueta">Factor</label>
            <select id="filtro-factor" className="campo-input" value={factor} disabled={!competencia}
                    onChange={(e) => setFactor(e.target.value)}>
              <option value="">{competencia ? "Todos" : "Elija antes la competencia"}</option>
              {factores.map((f) => <option key={f.codigo} value={f.codigo}>{f.nombre}</option>)}
            </select>
          </div>
          <CampoTexto etiqueta="Nombre de pregunta" placeholder="Ingrese un nombre o palabra clave"
                      value={nombre} onChange={(e) => setNombre(e.target.value)} />
          <div className="filtros-acciones">
            <button type="submit" className="btn btn-secundario" disabled={buscando}>Buscar</button>
            <button type="button" className="btn btn-cancelar" onClick={limpiarFiltros} disabled={buscando}>
              Limpiar
            </button>
          </div>
        </div>
      </form>

      {mensaje && <Alerta tipo={mensaje.tipo} mensaje={mensaje.texto} onCerrar={() => setMensaje(null)} />}

      <section className="seccion-resultados" aria-labelledby="titulo-resultados" aria-busy={buscando}>
        <h2 id="titulo-resultados" className="titulo-seccion">
          RESULTADOS DE BÚSQUEDA{preguntas ? ` (${preguntas.length})` : ""}
        </h2>
        {buscando && preguntas === null ? (
          <Cargando texto="Buscando preguntas…" />
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th scope="col">Competencia</th>
                  <th scope="col">Factor</th>
                  <th scope="col">Pregunta</th>
                  <th scope="col">Opción de respuesta</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {preguntas === null ? (
                  <tr><td colSpan={5} className="tabla-vacia">Elija al menos un criterio y presione Buscar.</td></tr>
                ) : preguntas.length === 0 ? (
                  <tr><td colSpan={5} className="tabla-vacia">No se encontraron preguntas con esos filtros.</td></tr>
                ) : (
                  preguntas.map((p) => (
                    <tr key={p.idPregunta}>
                      <td>{p.nombreCompetencia}</td>
                      <td>{p.nombreFactor}</td>
                      <td>
                        <span className="celda-destacada">{p.nombre}</span>
                        <span className="texto-pregunta">{p.pregunta}</span>
                      </td>
                      <td className="celda-secundaria">{p.nombreOpcionDeRespuesta ?? "—"}</td>
                      <td className="celda-acciones">
                        <Link href={`${RUTAS.preguntas}/${p.idPregunta}`} className="btn btn-chico btn-cancelar"
                              aria-label={`Modificar ${p.nombre}`}>
                          Modificar
                        </Link>
                        <button type="button" className="btn btn-chico btn-peligro-borde"
                                aria-label={`Eliminar ${p.nombre}`} onClick={() => setAEliminar(p)}>
                          Eliminar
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

      <ModalConfirmacion
        abierto={aEliminar !== null}
        titulo="Confirmar eliminación"
        mensaje={`Los datos de la pregunta ${aEliminar?.nombre ?? ""} serán eliminados del sistema.`}
        textoConfirmar="Eliminar"
        peligroso
        onConfirmar={confirmarBaja}
        onCancelar={() => setAEliminar(null)}
      />
    </div>
  );
}
