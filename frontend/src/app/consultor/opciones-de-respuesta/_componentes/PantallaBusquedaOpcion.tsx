"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { Alerta, type TipoAlerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { ModalConfirmacion } from "@/componentes/ModalConfirmacion";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { bajaOpcionDeRespuesta, buscarOpcionesDeRespuesta } from "@/servicios/opcionesDeRespuesta";
import type { OpcionDeRespuestaDTO } from "@/tipos/api";

/** Gestionar opciones de respuesta (PantallaBusquedaRespuesta.fxml) */
export function PantallaBusquedaOpcion() {
  const [nombre, setNombre] = useState("");
  const [opciones, setOpciones] = useState<OpcionDeRespuestaDTO[] | null>(null); // null = cargando
  const [buscando, setBuscando] = useState(false);
  const [mensaje, setMensaje] = useState<{ tipo: TipoAlerta; texto: string } | null>(null);
  const [aEliminar, setAEliminar] = useState<OpcionDeRespuestaDTO | null>(null);

  // filtro de la última búsqueda: se repite al volver del formulario
  const nombreAplicado = useRef("");

  useEffect(() => {
    buscarOpcionesDeRespuesta(nombreAplicado.current)
      .then(setOpciones)
      .catch((e) => {
        setMensaje({ tipo: "error", texto: mensajeDeError(e) });
        setOpciones([]);
      });
  }, []);

  useLayoutEffect(() => {
    return () => setMensaje(null);
  }, []);

  async function buscar(filtro: string) {
    nombreAplicado.current = filtro;
    setBuscando(true);
    try {
      setOpciones(await buscarOpcionesDeRespuesta(filtro));
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
      setOpciones([]);
    } finally {
      setBuscando(false);
    }
  }

  function enviarFiltro(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setMensaje(null);
    void buscar(nombre);
  }

  function limpiarFiltro() {
    setNombre("");
    setMensaje(null);
    void buscar("");
  }

  async function confirmarBaja() {
    if (!aEliminar) return;
    const opcion = aEliminar;
    setAEliminar(null);
    try {
      await bajaOpcionDeRespuesta(opcion.idOpcionDeRespuesta);
      setMensaje({
        tipo: "exito",
        texto: `Los datos de la opción de respuesta ${opcion.nombre} han sido eliminados del sistema.`,
      });
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) }); // 409: la usan preguntas activas
    }
    await buscar(nombreAplicado.current);
  }

  return (
    <div className="pagina">
      <div className="encabezado-pagina">
        <div>
          <h1 className="titulo">Gestionar Opciones de Respuesta</h1>
          <p className="subtitulo">
            Seleccione una opción de respuesta para modificarla o eliminarla, o dé de alta una nueva.
          </p>
        </div>
        <Link href={`${RUTAS.opcionesDeRespuesta}/nuevo`} className="btn btn-primario">＋ Nuevo</Link>
      </div>

      <form className="panel panel-ancho" onSubmit={enviarFiltro} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Filtros de Búsqueda</h2>
        <div className="filtros filtros-uno">
          <CampoTexto etiqueta="Opción de respuesta" placeholder="Ingrese un nombre o parte de él"
                      value={nombre} onChange={(e) => setNombre(e.target.value)} />
          <div className="filtros-acciones">
            <button type="submit" className="btn btn-secundario" disabled={buscando}>Buscar</button>
            <button type="button" className="btn btn-cancelar" onClick={limpiarFiltro} disabled={buscando}>
              Limpiar
            </button>
          </div>
        </div>
      </form>

      {mensaje && <Alerta tipo={mensaje.tipo} mensaje={mensaje.texto} onCerrar={() => setMensaje(null)} />}

      <section className="seccion-resultados" aria-labelledby="titulo-resultados" aria-busy={buscando}>
        <h2 id="titulo-resultados" className="titulo-seccion">
          RESULTADOS DE BÚSQUEDA{opciones ? ` (${opciones.length})` : ""}
        </h2>
        {opciones === null ? (
          <Cargando texto="Buscando opciones de respuesta…" />
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th scope="col">Nombre</th>
                  <th scope="col">Descripción</th>
                  <th scope="col">Ítems (en orden)</th>
                  <th scope="col" className="celda-numero">Preguntas</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {opciones.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="tabla-vacia">No se encontraron opciones de respuesta.</td>
                  </tr>
                ) : (
                  opciones.map((o) => (
                    <tr key={o.idOpcionDeRespuesta}>
                      <td className="celda-destacada">{o.nombre}</td>
                      <td className="celda-secundaria">{o.descripcion || "—"}</td>
                      <td>
                        <ol className="lista-items">
                          {o.items.map((i) => <li key={i.idItemOpcion}>{i.descripcion}</li>)}
                        </ol>
                      </td>
                      <td className="celda-numero">{o.cantidadPreguntas}</td>
                      <td className="celda-acciones">
                        <Link href={`${RUTAS.opcionesDeRespuesta}/${o.idOpcionDeRespuesta}`}
                              className="btn btn-chico btn-cancelar" aria-label={`Modificar ${o.nombre}`}>
                          Modificar
                        </Link>
                        <button type="button" className="btn btn-chico btn-peligro-borde"
                                aria-label={`Eliminar ${o.nombre}`} onClick={() => setAEliminar(o)}>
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
        mensaje={`Los datos de la opción de respuesta ${aEliminar?.nombre ?? ""} serán eliminados del sistema.`}
        textoConfirmar="Eliminar"
        peligroso
        onConfirmar={confirmarBaja}
        onCancelar={() => setAEliminar(null)}
      />
    </div>
  );
}
