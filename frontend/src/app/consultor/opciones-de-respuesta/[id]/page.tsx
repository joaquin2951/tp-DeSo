import { Suspense } from "react";
import type { Metadata } from "next";
import { Cargando } from "@/componentes/Cargando";
import { ModificarOpcion } from "./ModificarOpcion";

export const metadata: Metadata = { title: "Modificar opción de respuesta | Capit@l Humano" };

export default function PaginaModificarOpcion() {
  return (
    <Suspense fallback={<Cargando />}>
      <ModificarOpcion />
    </Suspense>
  );
}
