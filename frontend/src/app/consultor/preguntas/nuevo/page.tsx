import type { Metadata } from "next";
import { FormularioPregunta } from "../_componentes/FormularioPregunta";

export const metadata: Metadata = { title: "Alta de pregunta | Capit@l Humano" };

/** Alta de pregunta */
export default function PaginaAltaPregunta() {
  return <FormularioPregunta />;
}
