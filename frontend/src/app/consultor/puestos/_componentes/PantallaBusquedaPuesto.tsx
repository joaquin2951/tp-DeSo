"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { Alerta, type TipoAlerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { ModalConfirmacion } from "@/componentes/ModalConfirmacion";
import { mensajeDeError } from "@/lib/api";
import { formatearPuntaje } from "@/lib/formato";
import { RUTAS } from "@/lib/rutas";
import { bajaPuesto, buscarPuestos, obtenerEmpresas } from "@/servicios/puestos";
import type { FiltrosPuesto, PuestoDTO } from "@/tipos/api";

/**
 * Gestionar puestos
 */
export function PantallaBusquedaPuesto() {
  // lo que está escrito en los filtros
  const [codigo, setCodigo] = useState("");
  const [nombre, setNombre] = useState("");
  const [empresa, setEmpresa] = useState("");

  const [empresas, setEmpresas] = useState<string[]>([]);
  const [puestos, setPuestos] = useState<PuestoDTO[] | null>(null); // null = cargando
  const [buscando, setBuscando] = useState(false);
  const [mensaje, setMensaje] = useState<{ tipo: TipoAlerta; texto: string } | null>(null);
  const [aEliminar, setAEliminar] = useState<PuestoDTO | null>(null);

  //Filtros de la última búsqueda
  const filtrosAplicados = useRef<FiltrosPuesto>({});

  useEffect(() => {
    obtenerEmpresas()
      .then(setEmpresas)
      .catch((e) => setMensaje({ tipo: "error", texto: mensajeDeError(e) }));
    buscarPuestos(filtrosAplicados.current)
      .then(setPuestos)
      .catch((e) => {
        setMensaje({ tipo: "error", texto: mensajeDeError(e) });
        setPuestos([]);
      });
  }, []);

  
  useLayoutEffect(() => {
    return () => setMensaje(null);
  }, []);

  async function buscar(filtros: FiltrosPuesto) {
    filtrosAplicados.current = filtros;
    setBuscando(true);
    try {
      setPuestos(await buscarPuestos(filtros));
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
      setPuestos([]);
    } finally {
      setBuscando(false);
    }
  }

  function enviarFiltros(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setMensaje(null);
    void buscar({ codigo, nombre, empresa });
  }

  function limpiarFiltros() {
    setCodigo("");
    setNombre("");
    setEmpresa("");
    setMensaje(null);
    void buscar({});
  }

  async function confirmarBaja() {
    if (!aEliminar) return;
    const puesto = aEliminar;
    setAEliminar(null);
    try {
      await bajaPuesto(puesto.codigo);
      setMensaje({ tipo: "exito", texto: `Los datos del puesto ${puesto.nombre} han sido eliminados del sistema.` });
      // la empresa filtrada puede haberse quedado sin puestos activos
      const restantes = await obtenerEmpresas();
      setEmpresas(restantes);
      const filtroEmpresa = restantes.includes(empresa) ? empresa : "";
      setEmpresa(filtroEmpresa);
      await buscar({ codigo, nombre, empresa: filtroEmpresa });
    } catch (e) {
      setMensaje({ tipo: "error", texto: mensajeDeError(e) });
    }
  }

  return (
    <div className="pagina">
      <div className="encabezado-pagina">
        <div>
          <h1 className="titulo">Gestionar Puestos</h1>
          <p className="subtitulo">
            Filtre y seleccione un puesto para modificarlo o eliminarlo, o dé de alta uno nuevo.
          </p>
        </div>
        <Link href={`${RUTAS.puestos}/nuevo`} className="btn btn-primario">＋ Nuevo</Link>
      </div>

      <form className="panel panel-ancho" onSubmit={enviarFiltros} aria-label="Filtros de búsqueda">
        <h2 className="panel-titulo">Filtros de Búsqueda</h2>
        <div className="filtros">
          <CampoTexto etiqueta="Código" placeholder="Ingrese un código" inputMode="numeric" maxLength={9}
                      value={codigo} onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ""))} />
          <CampoTexto etiqueta="Nombre del puesto" placeholder="Ingrese un nombre o palabra clave"
                      value={nombre} onChange={(e) => setNombre(e.target.value)} />
          <div className="campo">
            <label htmlFor="filtro-empresa" className="campo-etiqueta">Empresa</label>
            <select id="filtro-empresa" className="campo-input" value={empresa}
                    onChange={(e) => setEmpresa(e.target.value)}>
              <option value="">Todas</option>
              {empresas.map((e) => <option key={e} value={e}>{e}</option>)}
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
                  <th scope="col">Descripción</th>
                  <th scope="col">Competencias requeridas (puntaje mínimo)</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {puestos.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="tabla-vacia">No se encontraron puestos con esos filtros.</td>
                  </tr>
                ) : (
                  puestos.map((p) => (
                    <tr key={p.codigo}>
                      <td className="celda-numero">{p.codigo}</td>
                      <td className="celda-destacada">{p.nombre}</td>
                      <td>{p.nombreEmpresa}</td>
                      <td className="celda-secundaria">{p.descripcion ?? "—"}</td>
                      <td>
                        {p.competencias
                          .map((c) => `${c.nombreCompetencia} (${formatearPuntaje(c.puntajeMinimo)})`)
                          .join(", ")}
                      </td>
                      <td className="celda-acciones">
                        <Link href={`${RUTAS.puestos}/${p.codigo}`} className="btn btn-chico btn-cancelar"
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
        mensaje={`Los datos del puesto ${aEliminar?.nombre ?? ""} serán eliminados del sistema.`}
        textoConfirmar="Eliminar"
        peligroso
        onConfirmar={confirmarBaja}
        onCancelar={() => setAEliminar(null)}
      />
    </div>
  );
}
