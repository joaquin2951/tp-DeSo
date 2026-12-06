"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { formatearFecha } from "@/lib/formato";
import { buscarPuestosParaOrdenDeMerito, generarOrdenDeMerito, obtenerEvaluacionesDelPuesto } from "@/servicios/ordenDeMerito";
import type { EvaluacionDTO, OrdenDeMeritoDTO, OrdenDeMeritoRequest, PuestoOrdenMeritoDTO } from "@/tipos/api";

interface Filtros {
  codigo?: string;
  nombre?: string;
  empresa?: string;
}

interface Props {
  onGenerado(pedido: OrdenDeMeritoRequest, orden: OrdenDeMeritoDTO): void;
}

/** filtrar los puestos, elegir uno y marcar las evaluaciones a incluir. */
export function BusquedaDePuestos({ onGenerado }: Props) {
  const [codigo, setCodigo] = useState("");
  const [nombre, setNombre] = useState("");
  const [empresa, setEmpresa] = useState("");
  const [puestos, setPuestos] = useState<PuestoOrdenMeritoDTO[] | null>(null);
  const [buscando, setBuscando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [elegido, setElegido] = useState<PuestoOrdenMeritoDTO | null>(null);
  const [evaluaciones, setEvaluaciones] = useState<EvaluacionDTO[] | null>(null);
  const [marcadas, setMarcadas] = useState<Set<number>>(new Set());
  const [avisoSeleccion, setAvisoSeleccion] = useState(false);
  const [generando, setGenerando] = useState(false);
  const panelEvaluaciones = useRef<HTMLElement>(null);

  const filtrosAplicados = useRef<Filtros>({});

  useEffect(() => {
    buscarPuestosParaOrdenDeMerito(filtrosAplicados.current)
      .then(setPuestos)
      .catch((e) => {
        setError(mensajeDeError(e));
        setPuestos([]);
      });
  }, []);

  useLayoutEffect(() => {
    return () => setError(null);
  }, []);

  async function buscar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setError(null);
    setElegido(null);
    setEvaluaciones(null);
    filtrosAplicados.current = { codigo, nombre, empresa };
    setBuscando(true);
    try {
      setPuestos(await buscarPuestosParaOrdenDeMerito(filtrosAplicados.current));
    } catch (err) {
      setError(mensajeDeError(err));
      setPuestos([]);
    } finally {
      setBuscando(false);
    }
  }

  async function elegir(puesto: PuestoOrdenMeritoDTO) {
    setError(null);
    setAvisoSeleccion(false);
    setElegido(puesto);
    setEvaluaciones(null);
    try {
      const lista = await obtenerEvaluacionesDelPuesto(puesto.codigo);
      setEvaluaciones(lista);
      setMarcadas(new Set(lista.map((ev) => ev.idEvaluacion))); // como en JavaFX: TODAS marcada al empezar
      panelEvaluaciones.current?.scrollIntoView({ behavior: "smooth", block: "start" });
    } catch (err) {
      setError(mensajeDeError(err));
      setEvaluaciones([]);
    }
  }

  function alternar(id: number) {
    setAvisoSeleccion(false);
    setMarcadas((previas) => {
      const nuevas = new Set(previas);
      if (nuevas.has(id)) nuevas.delete(id);
      else nuevas.add(id);
      return nuevas;
    });
  }

  function alternarTodas(marcar: boolean) {
    setAvisoSeleccion(false);
    setMarcadas(marcar && evaluaciones ? new Set(evaluaciones.map((ev) => ev.idEvaluacion)) : new Set());
  }

  async function generar() {
    if (!elegido || !evaluaciones) return;
    if (marcadas.size === 0) {
      setAvisoSeleccion(true);
      return;
    }
    const pedido: OrdenDeMeritoRequest = {
      codigoPuesto: elegido.codigo,
      idsEvaluacion: evaluaciones.filter((ev) => marcadas.has(ev.idEvaluacion)).map((ev) => ev.idEvaluacion),
    };
    setError(null);
    setGenerando(true);
    try {
      onGenerado(pedido, await generarOrdenDeMerito(pedido));
    } catch (err) {
      setError(mensajeDeError(err));
      setGenerando(false);
    }
  }

  const todasMarcadas = !!evaluaciones && evaluaciones.length > 0 && marcadas.size === evaluaciones.length;

  return (
    <div className="pagina">
      <div>
        <h1 className="titulo">Emitir Orden de Mérito</h1>
        <p className="subtitulo">
          Filtre los puestos de trabajo disponibles y seleccione uno para generar su orden de mérito.
        </p>
      </div>

      <form className="panel panel-ancho" onSubmit={buscar} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Filtros de Búsqueda</h2>
        <div className="filtros">
          <CampoTexto etiqueta="Código" placeholder="Ej: 12" inputMode="numeric"
                      value={codigo} onChange={(e) => setCodigo(e.target.value)} />
          <CampoTexto etiqueta="Nombre del Puesto" placeholder="Ingrese un nombre o parte de él"
                      value={nombre} onChange={(e) => setNombre(e.target.value)} />
          <CampoTexto etiqueta="Empresa" placeholder="Ingrese una empresa"
                      value={empresa} onChange={(e) => setEmpresa(e.target.value)} />
          <div className="filtros-acciones">
            <button type="submit" className="btn btn-secundario" disabled={buscando}>Buscar</button>
          </div>
        </div>
      </form>

      {error && <Alerta mensaje={error} onCerrar={() => setError(null)} />}

      <section aria-labelledby="titulo-puestos" aria-busy={buscando}>
        <h2 id="titulo-puestos" className="titulo-seccion">
          RESULTADOS DE BÚSQUEDA{puestos ? ` (${puestos.length})` : ""}
        </h2>
        {puestos === null ? (
          <Cargando texto="Buscando puestos…" />
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th scope="col">Código</th>
                  <th scope="col">Puesto</th>
                  <th scope="col">Empresa</th>
                  <th scope="col" className="celda-numero">Candidatos</th>
                  <th scope="col">Evaluaciones Completas</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {puestos.length === 0 ? (
                  <tr><td colSpan={6} className="tabla-vacia">No se encontraron puestos con esos filtros.</td></tr>
                ) : (
                  puestos.map((p) => (
                    <tr key={p.codigo} className={elegido?.codigo === p.codigo ? "fila-seleccionada" : undefined}>
                      <td className="celda-numero">{p.codigo}</td>
                      <td className="celda-destacada">{p.nombre}</td>
                      <td>{p.nombreEmpresa}</td>
                      <td className="celda-numero" title={p.candidatos.join("\n") || undefined}>{p.candidatos.length}</td>
                      <td className={p.evaluacionesCompletas.length ? undefined : "celda-secundaria"}>
                        {p.evaluacionesCompletas.length ? p.evaluacionesCompletas.join(", ") : "Ninguna"}
                      </td>
                      <td className="celda-acciones">
                        <button type="button" className="btn btn-chico btn-cancelar"
                                aria-pressed={elegido?.codigo === p.codigo}
                                aria-label={`Seleccionar ${p.nombre}`} onClick={() => elegir(p)}>
                          Seleccionar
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

      {elegido && (
        <section ref={panelEvaluaciones} className="panel panel-ancho seccion-desplazable"
                 aria-labelledby="titulo-evaluaciones">
          <h2 id="titulo-evaluaciones" className="panel-titulo">Seleccionar Evaluaciones</h2>
          <p className="texto-ayuda">
            Puesto seleccionado: <strong className="celda-destacada">{elegido.nombre}</strong> ({elegido.nombreEmpresa})
          </p>

          {evaluaciones === null ? (
            <Cargando texto="Buscando evaluaciones…" />
          ) : evaluaciones.length === 0 ? (
            <p className="tabla-vacia">El puesto no tiene evaluaciones.</p>
          ) : (
            <fieldset className="lista-casillas">
              <legend>Indique las evaluaciones a incluir en el Orden de Mérito:</legend>
              <label className="casilla casilla-todas">
                <input type="checkbox" checked={todasMarcadas}
                       ref={(el) => { if (el) el.indeterminate = marcadas.size > 0 && !todasMarcadas; }}
                       onChange={(e) => alternarTodas(e.target.checked)} />
                TODAS
              </label>
              {evaluaciones.map((ev) => (
                <label key={ev.idEvaluacion} className="casilla">
                  <input type="checkbox" checked={marcadas.has(ev.idEvaluacion)} onChange={() => alternar(ev.idEvaluacion)} />
                  <span>
                    Evaluación {ev.nroEvaluacion} — {formatearFecha(ev.fechaCreacion)}
                    <span className="celda-secundaria">
                      {" "}· {ev.cantidadCuestionarios} {ev.cantidadCuestionarios === 1 ? "cuestionario" : "cuestionarios"}
                    </span>
                  </span>
                </label>
              ))}
            </fieldset>
          )}

          {avisoSeleccion && <Alerta mensaje="Debe seleccionar al menos una evaluación." />}

          <div className="acciones">
            <button type="button" className="btn btn-cancelar" onClick={() => { setElegido(null); setEvaluaciones(null); }}>
              Cancelar
            </button>
            <button type="button" className="btn btn-primario" onClick={generar}
                    disabled={generando || !evaluaciones || evaluaciones.length === 0}>
              {generando ? "Generando…" : "Generar Orden de Mérito"}
            </button>
          </div>
        </section>
      )}
    </div>
  );
}
