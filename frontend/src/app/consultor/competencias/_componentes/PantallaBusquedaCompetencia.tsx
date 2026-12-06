"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { Alerta, type TipoAlerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { ModalConfirmacion } from "@/componentes/ModalConfirmacion";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { bajaCompetencia, buscarCompetencias } from "@/servicios/competencias";
import type { CompetenciaDTO } from "@/tipos/api";
import { NOMBRE_TIPO } from "./FormularioCompetencia";

/**
 * Gestionar competencias
 */
export function PantallaBusquedaCompetencia() {
  // lo que está escrito en el filtro
  const [nombre, setNombre] = useState("");

  const [competencias, setCompetencias] = useState<CompetenciaDTO[] | null>(null); // null = cargando
  const [buscando, setBuscando] = useState(false);
  const [mensaje, setMensaje] = useState<{ tipo: TipoAlerta; texto: string } | null>(null);
  const [aEliminar, setAEliminar] = useState<CompetenciaDTO | null>(null);

  // Filtro de la última búsqueda
  const filtroAplicado = useRef("");

  useEffect(() => {
    buscarCompetencias(filtroAplicado.current)
      .then(setCompetencias)
      .catch((e) => {
        setMensaje({ tipo: "error", texto: mensajeDeError(e) });
        setCompetencias([]);
      });
  }, []);

  useLayoutEffect(() => {
    return () => setMensaje(null);
  }, []);

  async function buscar(filtro: string) {
    filtroAplicado.current = filtro;
    setBuscando(true);
    try {
      setCompetencias(await buscarCompetencias(filtro));
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
      setCompetencias([]);
    } finally {
      setBuscando(false);
    }
  }

  function enviarFiltros(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setMensaje(null);
    void buscar(nombre);
  }

  function limpiarFiltros() {
    setNombre("");
    setMensaje(null);
    void buscar("");
  }

  async function confirmarBaja() {
    if (!aEliminar) return;
    const competencia = aEliminar;
    setAEliminar(null);
    try {
      await bajaCompetencia(competencia.codigo);
      setMensaje({
        tipo: "exito",
        texto: `Los datos de la competencia ${competencia.nombre} han sido eliminados del sistema.`,
      });
      await buscar(filtroAplicado.current);
    } catch (e) {
      // 409: la competencia tiene factores activos o la usa un puesto
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
    }
  }

  return (
    <div className="pagina">
      <div className="encabezado-pagina">
        <div>
          <h1 className="titulo">Gestionar Competencias</h1>
          <p className="subtitulo">
            Filtre y seleccione una competencia para modificarla o eliminarla, o dé de alta una nueva.
          </p>
        </div>
        <Link href={`${RUTAS.competencias}/nuevo`} className="btn btn-primario">＋ Nueva</Link>
      </div>

      <form className="panel panel-ancho" onSubmit={enviarFiltros} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Filtros de Búsqueda</h2>
        <div className="filtros">
          <CampoTexto etiqueta="Nombre de la competencia" placeholder="Ingrese un nombre o palabra clave"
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
          RESULTADOS DE BÚSQUEDA{competencias ? ` (${competencias.length})` : ""}
        </h2>
        {competencias === null ? (
          <Cargando texto="Buscando competencias…" />
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th scope="col">Código</th>
                  <th scope="col">Competencia</th>
                  <th scope="col">Tipo</th>
                  <th scope="col">Descripción</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {competencias.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="tabla-vacia">No se encontraron competencias con ese filtro.</td>
                  </tr>
                ) : (
                  competencias.map((c) => (
                    <tr key={c.codigo}>
                      <td className="celda-numero">{c.codigo}</td>
                      <td className="celda-destacada">{c.nombre}</td>
                      <td>{c.tipo ? NOMBRE_TIPO[c.tipo] : "—"}</td>
                      <td className="celda-secundaria">{c.descripcion ?? "—"}</td>
                      <td className="celda-acciones">
                        <Link href={`${RUTAS.competencias}/${c.codigo}`} className="btn btn-chico btn-cancelar"
                              aria-label={`Modificar ${c.nombre}`}>
                          Modificar
                        </Link>
                        <button type="button" className="btn btn-chico btn-peligro-borde"
                                aria-label={`Eliminar ${c.nombre}`} onClick={() => setAEliminar(c)}>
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
        mensaje={`Los datos de la competencia ${aEliminar?.nombre ?? ""} serán eliminados del sistema.`}
        textoConfirmar="Eliminar"
        peligroso
        onConfirmar={confirmarBaja}
        onCancelar={() => setAEliminar(null)}
      />
    </div>
  );
}
