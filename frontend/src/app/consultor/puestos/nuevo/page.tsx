import type { Metadata } from "next";
import { FormularioPuesto } from "../_componentes/FormularioPuesto";

export const metadata: Metadata = { title: "Alta de puesto | Capit@l Humano" };

/** Alta de puesto */
export default function PaginaAltaPuesto() {
  return <FormularioPuesto />;
}
