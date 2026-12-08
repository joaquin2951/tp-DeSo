"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { Alerta, type TipoAlerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { ModalConfirmacion } from "@/componentes/ModalConfirmacion";
import { mensajeDeError } from "@/lib/api";
import { formatearPuntaje } from "@/lib/formato";
import { RUTAS } from "@/lib/rutas";
import { bajaFactor, buscarFactores } from "@/servicios/factores";
import type { FiltrosFactor, FactorDTO } from "@/tipos/api";

/**
 * Gestionar factores
 */
export function PantallaBusquedaFactor() {
  // lo que está escrito en los filtros
  const [competenciaSeleccionada, setCompetenciaSeleccionada] = useState("");
  const [factorSeleccionado, setFactorSeleccionado] = useState("");
  const [factoresDisponibles, setFactoresDisponibles] = useState<FactorDTO[]>([]);
  const [factores, setFactores] = useState<FactorDTO[] | null>(null);

  const [buscando, setBuscando] = useState(false);
  const [mensaje, setMensaje] = useState<{ tipo: TipoAlerta; texto: string } | null>(null);
  const [aEliminar, setAEliminar] = useState<FactorDTO | null>(null);

  const competenciasDisponibles = Array.from(
    new Map(factoresDisponibles.map(
      (f) => [String(f.codigoCompetencia), f.nombreCompetencia])),
  )

  const factoresDeCompetencia = factoresDisponibles.filter(
    (f) => !competenciaSeleccionada || String(f.codigoCompetencia) === competenciaSeleccionada,
  );

  const factoresParaSeleccionar = Array.from(
    new Map(factoresDeCompetencia.map(
      (f) => [String(f.codigo), f.nombre] as const)),
  );

  //Filtros de la última búsqueda
  const filtrosAplicados = useRef<FiltrosFactor>({});

  useEffect(() => {
    buscarFactores({})
      .then((data) => {
        setFactoresDisponibles(data);
        setFactores(data);
      })
      .catch((e) => { 
        setMensaje({ tipo: "error", texto: mensajeDeError(e) });
        setFactoresDisponibles([]);
        setFactores([]);
      });
  }, []);

  
  useLayoutEffect(() => {
    return () => setMensaje(null);
  }, []);

  async function buscar(filtros: FiltrosFactor) {
    filtrosAplicados.current = filtros;
    setBuscando(true);
    try {
      setFactores(await buscarFactores(filtros));
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
      setFactores([]);
    } finally {
      setBuscando(false);
    }
  }

  function enviarFiltros(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setMensaje(null);
    void buscar({ competencia: competenciaSeleccionada, codigo: factorSeleccionado });
  }

  function limpiarFiltros() {
    setCompetenciaSeleccionada("");
    setFactorSeleccionado("");
    setMensaje(null);
    void buscar({});
  }

  async function confirmarBaja() {
    if (!aEliminar) return;
    const factor = aEliminar;
    setAEliminar(null);
    try {
      await bajaFactor(factor.codigo);
      setMensaje({ tipo: "exito", texto: `Los datos del factor ${factor.nombre} han sido eliminados del sistema.` });

      const disponibles = await buscarFactores({});
      setFactoresDisponibles(disponibles);

      const competenciaValida = competenciaSeleccionada && disponibles.some(
        (f) => String(f.codigoCompetencia) === competenciaSeleccionada,
      )
        ? competenciaSeleccionada
        : "";
      const factorValido = factorSeleccionado && disponibles.some(
        (f) => String(f.codigo) === factorSeleccionado)
        ? factorSeleccionado
        : "";
    setCompetenciaSeleccionada(competenciaValida);
    setFactorSeleccionado(factorValido);
    
    await buscar({ competencia: competenciaValida || undefined, codigo: factorValido || undefined, });
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
    }
  }

  return (
    <div className="pagina">
      <div className="encabezado-pagina">
        <div>
          <h1 className="titulo">Gestionar Factores</h1>
          <p className="subtitulo">
            Filtre y seleccione un factor para modificarlo o eliminarlo, o dé de alta uno nuevo.
          </p>
        </div>
        <Link href={`${RUTAS.factores}/nuevo`} className="btn btn-primario">＋ Nuevo</Link>
      </div>

      <form className="panel panel-ancho" onSubmit={enviarFiltros} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Filtros de Búsqueda</h2>
        <div className="filtros">
          <div className="campo">
            <label htmlFor="filtro-competencia" className="campo-etiqueta">Competencia</label>
            <select id="filtro-competencia" className="campo-input" value={competenciaSeleccionada}
                    onChange={(e) => {
                    setCompetenciaSeleccionada(e.target.value);
                    setFactorSeleccionado("");}}>
              <option value="">Todas</option>
              {competenciasDisponibles.map(([codigo, nombre]) => (<option key={codigo} value={codigo}>{nombre}</option>))}
            </select>
          </div>
          <div className="campo">
            <label htmlFor="filtro-factor" className="campo-etiqueta">Factor</label>
            <select id="filtro-factor" className="campo-input" value={factorSeleccionado}
                    onChange={(e) => setFactorSeleccionado(e.target.value)}>
              <option value="">Todos</option>
              {factoresParaSeleccionar.map(([codigo, nombre]) => (<option key={codigo} value={codigo}>{nombre}</option>))}
            </select>
          </div>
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
          RESULTADOS DE BÚSQUEDA{factores ? ` (${factores.length})` : ""}
        </h2>
        {factores === null ? (
          <Cargando texto="Buscando factores…" />
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th scope="col">Código</th>
                  <th scope="col">Competencia</th>
                  <th scope="col">Factor</th>
                  <th scope="col">Descripción</th>
                  <th scope="col">Orden</th>
                  <th scope="col">Preguntas</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {factores.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="tabla-vacia">No se encontraron factores con esos filtros.</td>
                  </tr>
                ) : (
                  factores.map((f) => (
                    <tr key={f.codigo}>
                      <td className="celda-numero">{f.codigo}</td>
                      <td className="celda-destacada">{f.nombreCompetencia}</td>
                      <td className="celda-destacada">{f.nombre}</td>
                      <td className="celda-secundaria">{f.descripcion ?? "—"}</td>
                      <td className="celda-numero">{f.nroOrden}</td>
                      <td className="celda-numero">{f.cantidadPreguntas}</td>
                      <td className="celda-acciones">
                        <Link href={`${RUTAS.factores}/${f.codigo}`} className="btn btn-chico btn-cancelar"
                              aria-label={`Modificar ${f.nombre}`}>
                          Modificar
                        </Link>
                        <button type="button" className="btn btn-chico btn-peligro-borde"
                                aria-label={`Eliminar ${f.nombre}`} onClick={() => setAEliminar(f)}>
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
        mensaje={`Los datos del factor ${aEliminar?.nombre ?? ""} serán eliminados del sistema.`}
        textoConfirmar="Eliminar"
        peligroso
        onConfirmar={confirmarBaja}
        onCancelar={() => setAEliminar(null)}
      />
    </div>
  );
}
