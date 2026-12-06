import { Suspense } from "react";
import type { Metadata } from "next";
import { Cargando } from "@/componentes/Cargando";
import { ModificarCompetencia } from "./ModificarCompetencia";

export const metadata: Metadata = { title: "Modificar Competencia | Capit@l Humano" };

/** Modificar Competencia: /consultor/Competencia/20 */
export default function PaginaModificarCompetencia() {
  return (
    <Suspense fallback={<Cargando />}>
      <ModificarCompetencia />
    </Suspense>
  );
}
