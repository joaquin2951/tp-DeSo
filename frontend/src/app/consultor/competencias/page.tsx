import type { Metadata } from "next";
import { PantallaBusquedaCompetencia } from "./_componentes/PantallaBusquedaCompetencia";

export const metadata: Metadata = { title: "Competencia | Capit@l Humano" };

export default function PaginaCompetencia() {
  return <PantallaBusquedaCompetencia />;
}
