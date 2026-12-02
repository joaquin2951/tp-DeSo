"use client";

import { cerrarSesion, useSesion } from "@/lib/sesion";

/**
 * PROVISORIA: acá va la pantalla de instrucciones del CU26 (PantallaCuestionarioInstrucciones.fxml).
 * Endpoints: POST /api/cuestionario/ingreso, /inicio, /bloques/{nro}/respuestas y /finalizacion.
 */
export default function PaginaCuestionario() {
  const sesion = useSesion();
  return (
    <div className="panel">
      <h1 className="titulo">Hola{sesion ? `, ${sesion.nombre}` : ""}</h1>
      <p className="subtitulo">El login de candidato funciona. Esta pantalla la reemplaza el CU26.</p>
      <button type="button" className="btn btn-cancelar" onClick={() => cerrarSesion()}>Salir</button>
    </div>
  );
}
