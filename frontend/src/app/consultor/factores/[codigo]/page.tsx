import { Suspense } from "react";
import type { Metadata } from "next";
import { Cargando } from "@/componentes/Cargando";
import { ModificarFactor } from "./ModificarFactor";

export const metadata: Metadata = { title: "Modificar factor | Capit@l Humano" };

/** Modificar factor: /consultor/factores/20 */
export default function PaginaModificarFactor() {
  return (
    <Suspense fallback={<Cargando />}>
      <ModificarFactor />
    </Suspense>
  );
}
