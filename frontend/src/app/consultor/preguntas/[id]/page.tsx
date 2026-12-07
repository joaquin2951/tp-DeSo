import { Suspense } from "react";
import type { Metadata } from "next";
import { Cargando } from "@/componentes/Cargando";
import { ModificarPregunta } from "./ModificarPregunta";

export const metadata: Metadata = { title: "Modificar pregunta | Capit@l Humano" };

/** Modificar pregunta */
export default function PaginaModificarPregunta() {
  return (
    <Suspense fallback={<Cargando />}>
      <ModificarPregunta />
    </Suspense>
  );
}
