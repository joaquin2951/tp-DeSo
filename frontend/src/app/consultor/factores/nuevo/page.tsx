import type { Metadata } from "next";
import { FormularioFactor } from "../_componentes/FormularioFactor";

export const metadata: Metadata = { title: "Alta de factor | Capit@l Humano" };

/** Alta de factor */
export default function PaginaAltaFactor() {
  return <FormularioFactor />;
}
