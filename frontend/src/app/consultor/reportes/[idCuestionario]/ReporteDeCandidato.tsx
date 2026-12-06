"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { abrirPestaniaParaImprimir } from "@/lib/archivos";
import { formatearDecimal, formatearFecha } from "@/lib/formato";
import { RUTAS } from "@/lib/rutas";
import { descargarReporteComparativo, obtenerReporteComparativo } from "@/servicios/reportes";
import type { FilaComparativaDTO, ReporteComparativoDTO } from "@/tipos/api";
import { GraficoComparativo } from "../_componentes/GraficoComparativo";

/** Reporte de candidato */
export function ReporteDeCandidato() {
  const { idCuestionario } = useParams<{ idCuestionario: string }>();
  const idValido = /^\d{1,9}$/.test(idCuestionario);
  const [reporte, setReporte] = useState<ReporteComparativoDTO | null>(null);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [errorImpresion, setErrorImpresion] = useState<string | null>(null);
  const [imprimiendo, setImprimiendo] = useState(false);

  useEffect(() => {
    if (!idValido) return;
    let vigente = true;
    obtenerReporteComparativo(Number(idCuestionario))
      .then((r) => { if (vigente) setReporte(r); })
      .catch((e) => { if (vigente) setErrorCarga(mensajeDeError(e)); });
    return () => { vigente = false; };
  }, [idCuestionario, idValido]);

  async function imprimir() {
    setErrorImpresion(null);
    const pestania = abrirPestaniaParaImprimir(); // en el mismo clic, antes de esperar a la API
    setImprimiendo(true);
    try {
      pestania.mostrar(await descargarReporteComparativo(Number(idCuestionario)));
    } catch (e) {
      pestania.cerrar();
      setErrorImpresion(mensajeDeError(e));
    } finally {
      setImprimiendo(false);
    }
  }

  const error = idValido ? errorCarga : `No existe el cuestionario ${idCuestionario}`;
  if (error) {
    return (
      <div className="formulario">
        <Alerta mensaje={error} />
        <Link href={RUTAS.reporteComparativo} className="enlace-volver">❮ Volver a la búsqueda</Link>
      </div>
    );
  }
  if (!reporte) return <Cargando texto="Armando el reporte…" />;

  return (
    <div className="pagina reporte">
      <Link href={RUTAS.reporteComparativo} className="enlace-volver">❮ Volver a la búsqueda</Link>

      <div className="encabezado-pagina">
        <div>
          <h1 className="titulo">Reporte de Candidato</h1>
          <p className="subtitulo">Requerido por la función vs. obtenido por el candidato, por competencia.</p>
        </div>
        <button type="button" className="btn btn-secundario" onClick={imprimir} disabled={imprimiendo}>
          {imprimiendo ? "Preparando…" : "🖨 Imprimir"}
        </button>
      </div>

      {errorImpresion && <Alerta mensaje={errorImpresion} onCerrar={() => setErrorImpresion(null)} />}

      <dl className="panel panel-ancho datos-reporte">
        <div><dt>Emitido</dt><dd>{formatearFecha(reporte.emitidoFecha)} a las {reporte.emitidoHora.slice(0, 8)}</dd></div>
        <div><dt>Por el usuario</dt><dd>{reporte.nombreUsuarioEmision} — {reporte.dniUsuarioEmision}</dd></div>
        <div><dt>Función</dt><dd>{reporte.nombreFuncion}</dd></div>
        <div><dt>Candidato</dt><dd>{reporte.nombreCandidato}</dd></div>
        <div><dt>Empresa</dt><dd>{reporte.nombreEmpresa}</dd></div>
        <div><dt>DNI</dt><dd>{reporte.dniCandidato}</dd></div>
      </dl>

      <section aria-labelledby="titulo-tabla">
        <h2 id="titulo-tabla" className="titulo-seccion">REQUERIDO VS. OBTENIDO POR COMPETENCIA</h2>
        <div className="tabla-contenedor">
          <table className="tabla">
            <thead>
              <tr>
                <th scope="col">Competencia</th>
                <th scope="col" className="celda-numero">Valor requerido</th>
                <th scope="col" className="celda-numero">Valor obtenido</th>
                <th scope="col" className="celda-numero">Diferencia</th>
                <th scope="col" className="celda-centrada">Estado</th>
              </tr>
            </thead>
            <tbody>
              {[...reporte.filasCompetencias, reporte.filaTotal].map((fila) => (
                <FilaDelReporte key={fila.total ? "total" : fila.nombreCompetencia} fila={fila} />
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <div className={reporte.aprobado ? "resultado resultado-aprobado" : "resultado resultado-no-aprobado"}
           role="status">
        Resultado: <strong>{reporte.aprobado ? "APROBADO" : "NO APROBADO"}</strong>
      </div>

      <section aria-labelledby="titulo-grafico">
        <h2 id="titulo-grafico" className="titulo-seccion">GRÁFICO COMPARATIVO</h2>
        <div className="panel panel-ancho">
          <GraficoComparativo filas={reporte.filasCompetencias} />
        </div>
      </section>
    </div>
  );
}

function FilaDelReporte({ fila }: { fila: FilaComparativaDTO }) {
  return (
    <tr className={fila.total ? "fila-total" : undefined}>
      <td className={fila.total ? undefined : "celda-destacada"}>{fila.total ? "TOTAL" : fila.nombreCompetencia}</td>
      <td className="celda-numero">{formatearDecimal(fila.puntajeRequerido)}</td>
      <td className="celda-numero">{formatearDecimal(fila.puntajeObtenido)}</td>
      <td className={`celda-numero ${fila.diferencia < 0 ? "texto-no" : "texto-ok"}`}>
        {formatearDecimal(fila.diferencia, true)}
      </td>
      <td className="celda-centrada">
        {fila.cumple
          ? <span className="texto-ok" aria-label="Cumple">✔</span>
          : <span className="texto-no" aria-label="No cumple">✖</span>}
      </td>
    </tr>
  );
}
