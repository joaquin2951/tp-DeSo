import type { Metadata } from "next";
import { AsistenteEvaluacion } from "./_componentes/AsistenteEvaluacion";

export const metadata: Metadata = { title: "Evaluar candidatos | Capit@l Humano" };

/** CU25 - Evaluar candidatos. */
export default function PaginaEvaluarCandidatos() {
  return <AsistenteEvaluacion />;
}
