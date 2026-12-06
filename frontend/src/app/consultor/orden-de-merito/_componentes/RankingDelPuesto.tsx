"use client";

import { useState } from "react";
import { Alerta } from "@/componentes/Alerta";
import { mensajeDeError } from "@/lib/api";
import { abrirPestaniaParaImprimir } from "@/lib/archivos";
import { formatearDecimal, formatearFecha } from "@/lib/formato";
import { descargarOrdenDeMerito } from "@/servicios/ordenDeMerito";
import type { EstadoFinal, LineaOrdenDeMeritoDTO, OrdenDeMeritoDTO, OrdenDeMeritoRequest } from "@/tipos/api";

interface Props {
  pedido: OrdenDeMeritoRequest;
  orden: OrdenDeMeritoDTO;
  onVolver(): void;
}

/** La inicial que se muestra en la columna Estado del resto de los candidatos. */
const INICIAL: Partial<Record<EstadoFinal, string>> = { ACTIVO: "A", EN_PROCESO: "E", INCOMPLETO: "I", SIN_CONTESTAR: "S" };
const NOMBRE_ESTADO: Partial<Record<EstadoFinal, string>> = {
  ACTIVO: "Activo", EN_PROCESO: "En proceso", INCOMPLETO: "Incompleto", SIN_CONTESTAR: "Sin contestar",
};


export function RankingDelPuesto({ pedido, orden, onVolver }: Props) {
  const [error, setError] = useState<string | null>(null);
  const [imprimiendo, setImprimiendo] = useState(false);

  const aprobados = orden.lineasRanking.filter((l) => l.estadoFinal === "APROBADO");
  const noAprobados = orden.lineasRanking.filter((l) => l.estadoFinal === "NO_APROBADO");
  const resto = orden.lineasRanking.filter((l) => l.estadoFinal !== "APROBADO" && l.estadoFinal !== "NO_APROBADO");

  async function imprimir() {
    setError(null);
    const pestania = abrirPestaniaParaImprimir(); // en el mismo clic, antes de esperar a la API
    setImprimiendo(true);
    try {
      pestania.mostrar(await descargarOrdenDeMerito(pedido));
    } catch (e) {
      pestania.cerrar();
      setError(mensajeDeError(e));
    } finally {
      setImprimiendo(false);
    }
  }

  return (
    <div className="pagina reporte">
      <button type="button" className="enlace-volver boton-enlace" onClick={onVolver}>❮ Volver a la búsqueda</button>

      <div className="encabezado-pagina">
        <div>
          <h1 className="titulo">Reporte - Orden de Mérito</h1>
          <p className="subtitulo">
            {orden.nombrePuesto} ({orden.nombreEmpresa}) · Fecha de emisión: {formatearFecha(orden.fechaGeneracion)}
          </p>
        </div>
        <button type="button" className="btn btn-secundario" onClick={imprimir} disabled={imprimiendo}>
          {imprimiendo ? "Preparando…" : "🖨 Imprimir"}
        </button>
      </div>

      {error && <Alerta mensaje={error} onCerrar={() => setError(null)} />}

      <dl className="panel panel-ancho datos-reporte">
        <div><dt>Puesto</dt><dd>{orden.codigoPuesto} — {orden.nombrePuesto}</dd></div>
        <div><dt>Empresa</dt><dd>{orden.nombreEmpresa}</dd></div>
        <div><dt>Postulantes</dt><dd>{orden.cantidadPostulantes}</dd></div>
        <div><dt>Evaluaciones</dt><dd>{orden.evaluaciones.join(" · ")}</dd></div>
      </dl>

      <TablaRankeada id="aprobados" titulo="Candidatos Aprobados (Cumplen Ponderaciones Mínimas)"
                     lineas={aprobados} vacia="Ningún candidato cumple las ponderaciones mínimas." />
      <TablaRankeada id="no-aprobados" titulo="Candidatos NO Aprobados (NO Cumplen Ponderaciones Mínimas)"
                     lineas={noAprobados} vacia="Todos los candidatos con el cuestionario completo aprobaron." />

      <section aria-labelledby="titulo-resto">
        <h2 id="titulo-resto" className="titulo-seccion">
          RESTO CANDIDATOS (CUESTIONARIO INCOMPLETO) ({resto.length})
        </h2>
        <div className="tabla-contenedor">
          <table className="tabla">
            <thead>
              <tr>
                <th scope="col" className="celda-centrada">Estado</th>
                <th scope="col">Tipo Doc</th>
                <th scope="col">Nro Doc</th>
                <th scope="col">Apellido</th>
                <th scope="col">Nombre</th>
                <th scope="col">Fecha Inicio</th>
                <th scope="col">Último Ingreso</th>
                <th scope="col" className="celda-numero">Accesos</th>
              </tr>
            </thead>
            <tbody>
              {resto.length === 0 ? (
                <tr><td colSpan={8} className="tabla-vacia">Todos los candidatos completaron el cuestionario.</td></tr>
              ) : (
                resto.map((l, i) => (
                  <tr key={`${l.tipoDocumento}-${l.nroDocumento}-${i}`}>
                    <td className="celda-centrada">
                      <abbr className="estado-inicial" title={NOMBRE_ESTADO[l.estadoFinal] ?? l.estadoFinal}>
                        {INICIAL[l.estadoFinal] ?? "?"}
                      </abbr>
                    </td>
                    <td>{l.tipoDocumento}</td>
                    <td>{l.nroDocumento}</td>
                    <td className="celda-destacada">{l.apellidoCandidato}</td>
                    <td>{l.nombreCandidato}</td>
                    <td>{formatearFecha(l.fechaInicio)}</td>
                    <td>{formatearFecha(l.fechaUltimoIngreso)}</td>
                    <td className="celda-numero">{l.accesos}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <p className="texto-ayuda leyenda">Estado: A = Activo, E = En proceso, I = Incompleto, S = Sin contestar</p>
      </section>
    </div>
  );
}

function TablaRankeada({ id, titulo, lineas, vacia }: {
  id: string;
  titulo: string;
  lineas: LineaOrdenDeMeritoDTO[];
  vacia: string;
}) {
  return (
    <section aria-labelledby={`titulo-${id}`}>
      <h2 id={`titulo-${id}`} className="titulo-seccion">{titulo.toUpperCase()} ({lineas.length})</h2>
      <div className="tabla-contenedor">
        <table className="tabla">
          <thead>
            <tr>
              <th scope="col" className="celda-numero">#</th>
              <th scope="col">Tipo Doc</th>
              <th scope="col">Nro Doc</th>
              <th scope="col">Apellido</th>
              <th scope="col">Nombre</th>
              <th scope="col" className="celda-numero">Puntaje</th>
              <th scope="col">Fecha Inicio</th>
              <th scope="col">Fecha Fin</th>
              <th scope="col" className="celda-numero">Accesos</th>
            </tr>
          </thead>
          <tbody>
            {lineas.length === 0 ? (
              <tr><td colSpan={9} className="tabla-vacia">{vacia}</td></tr>
            ) : (
              lineas.map((l, i) => (
                <tr key={`${l.tipoDocumento}-${l.nroDocumento}-${i}`}>
                  <td className="celda-numero celda-destacada">{l.posicionRanking}</td>
                  <td>{l.tipoDocumento}</td>
                  <td>{l.nroDocumento}</td>
                  <td className="celda-destacada">{l.apellidoCandidato}</td>
                  <td>{l.nombreCandidato}</td>
                  <td className="celda-numero">{l.puntajeFinal === null ? "-" : formatearDecimal(l.puntajeFinal)}</td>
                  <td>{formatearFecha(l.fechaInicio)}</td>
                  <td>{formatearFecha(l.fechaFin)}</td>
                  <td className="celda-numero">{l.accesos}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}
