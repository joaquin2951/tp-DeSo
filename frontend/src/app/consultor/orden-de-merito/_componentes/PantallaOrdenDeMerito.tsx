"use client";

import { useLayoutEffect, useState } from "react";
import type { OrdenDeMeritoDTO, OrdenDeMeritoRequest } from "@/tipos/api";
import { BusquedaDePuestos } from "./BusquedaDePuestos";
import { RankingDelPuesto } from "./RankingDelPuesto";

/**
 * Emitir orden de merito
 */
export function PantallaOrdenDeMerito() {
  const [resultado, setResultado] = useState<{ pedido: OrdenDeMeritoRequest; orden: OrdenDeMeritoDTO } | null>(null);

  useLayoutEffect(() => {
    return () => setResultado(null);
  }, []);

  if (resultado) {
    return <RankingDelPuesto pedido={resultado.pedido} orden={resultado.orden} onVolver={() => setResultado(null)} />;
  }
  return <BusquedaDePuestos onGenerado={(pedido, orden) => setResultado({ pedido, orden })} />;
}
