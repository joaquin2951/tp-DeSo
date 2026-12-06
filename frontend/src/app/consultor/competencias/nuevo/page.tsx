import type { Metadata } from "next";
import { FormularioCompetencia } from "../_componentes/FormularioCompetencia";

export const metadata: Metadata = { title: "Alta de Competencia | Capit@l Humano" };

/** Alta de Competencia  */
export default function PaginaAltaCompetencia() {
  return <FormularioCompetencia />;
}
