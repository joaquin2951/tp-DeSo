import type { Metadata } from "next";
import { PantallaBusquedaOpcion } from "./_componentes/PantallaBusquedaOpcion";

export const metadata: Metadata = { title: "Opciones de respuesta | Capit@l Humano" };

export default function PaginaOpcionesDeRespuesta() {
  return <PantallaBusquedaOpcion />;
}
