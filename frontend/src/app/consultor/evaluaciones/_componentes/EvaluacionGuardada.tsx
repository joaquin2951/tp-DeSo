"use client";

import { useState } from "react";
import Link from "next/link";
import { Alerta } from "@/componentes/Alerta";
import { mensajeDeError } from "@/lib/api";
import { guardarArchivo } from "@/lib/archivos";
import { RUTAS } from "@/lib/rutas";
import { descargarExcelDeClaves } from "@/servicios/evaluaciones";
import type { ClavesCandidatoDTO, PuestoDTO } from "@/tipos/api";
import { TablaDeClaves } from "./TablaDeClaves";

interface Props {
  funcion: PuestoDTO;
  claves: ClavesCandidatoDTO[];
  onEvaluarOtros(): void;
}

/**
 * Después de Finalizar. En JavaFX era la ventana "¿Desea exportar la lista de candidatos con sus claves a un
 * archivo Excel?"; acá queda en pantalla, y el Excel se puede descargar las veces que haga falta.
 */
export function EvaluacionGuardada({ funcion, claves, onEvaluarOtros }: Props) {
  const [descargando, setDescargando] = useState(false);
  const [descargado, setDescargado] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function descargar() {
    setError(null);
    setDescargando(true);
    try {
      const archivo = await descargarExcelDeClaves({ codigoPuesto: funcion.codigo, claves });
      guardarArchivo(archivo);
      setDescargado(archivo.nombre);
    } catch (e) {
      setError(mensajeDeError(e));
    } finally {
      setDescargando(false);
    }
  }

  return (
    <>
      <div className="panel panel-resultado" role="status">
        <h2 className="titulo">Datos guardados</h2>
        <p className="subtitulo">
          Datos guardados correctamente: {claves.length} {claves.length === 1 ? "candidato" : "candidatos"} para
          {" "}{funcion.nombre} ({funcion.nombreEmpresa}). ¿Desea exportar la lista de candidatos con sus claves a un
          archivo Excel?
        </p>
        <div className="acciones acciones-izquierda">
          <button type="button" className="btn btn-primario" onClick={descargar} disabled={descargando}>
            {descargando ? "Preparando…" : "⬇ Sí, descargar Excel"}
          </button>
          <button type="button" className="btn btn-cancelar" onClick={onEvaluarOtros}>Evaluar otros candidatos</button>
          <Link href={RUTAS.inicioConsultor} className="btn btn-cancelar">Volver al inicio</Link>
        </div>
      </div>

      {descargado && <Alerta tipo="exito" mensaje={`Se descargó el archivo ${descargado}.`} onCerrar={() => setDescargado(null)} />}
      {error && <Alerta mensaje={error} onCerrar={() => setError(null)} />}

      <section aria-labelledby="titulo-guardados">
        <h2 id="titulo-guardados" className="titulo-seccion">CANDIDATOS EVALUADOS</h2>
        <TablaDeClaves claves={claves} />
      </section>
    </>
  );
}
