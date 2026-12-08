import type { Metadata } from "next";
import { PantallaBusquedaFactor } from "./_componentes/PantallaBusquedaFactor";

export const metadata: Metadata = { title: "Factores | Capit@l Humano" };

export default function PaginaFactores() {
  return <PantallaBusquedaFactor />;
}
