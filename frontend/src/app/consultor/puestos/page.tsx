import type { Metadata } from "next";
import { PantallaBusquedaPuesto } from "./_componentes/PantallaBusquedaPuesto";

export const metadata: Metadata = { title: "Puestos | Capit@l Humano" };

export default function PaginaPuestos() {
  return <PantallaBusquedaPuesto />;
}
