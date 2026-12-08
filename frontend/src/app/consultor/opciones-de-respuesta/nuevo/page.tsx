import type { Metadata } from "next";
import { FormularioOpcion } from "../_componentes/FormularioOpcion";

export const metadata: Metadata = { title: "Alta de opción de respuesta | Capit@l Humano" };

/** Alta de opción de respuesta */
export default function PaginaAltaOpcion() {
  return <FormularioOpcion />;
}
