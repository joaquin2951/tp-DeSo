import type { Metadata } from "next";
import { PantallaReporteComparativo } from "./_componentes/PantallaReporteComparativo";

export const metadata: Metadata = { title: "Reporte comparativo | Capit@l Humano" };

/** Emitir reporte comparativo */
export default function PaginaReporteComparativo() {
  return <PantallaReporteComparativo />;
}
