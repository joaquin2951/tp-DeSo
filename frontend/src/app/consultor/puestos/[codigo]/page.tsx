import { Suspense } from "react";
import type { Metadata } from "next";
import { Cargando } from "@/componentes/Cargando";
import { ModificarPuesto } from "./ModificarPuesto";

export const metadata: Metadata = { title: "Modificar puesto | Capit@l Humano" };

/** Modificar puesto: /consultor/puestos/20 */
export default function PaginaModificarPuesto() {
  return (
    <Suspense fallback={<Cargando />}>
      <ModificarPuesto />
    </Suspense>
  );
}
