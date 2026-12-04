import type { Metadata } from "next";
import { CuestionarioDelCandidato } from "./_componentes/CuestionarioDelCandidato";

export const metadata: Metadata = { title: "Cuestionario | Capit@l Humano" };

/** Completar cuestionario */
export default function PaginaCuestionario() {
  return <CuestionarioDelCandidato />;
}
