import type { Metadata } from "next";
import { PantallaBusquedaPregunta } from "./_componentes/PantallaBusquedaPregunta";

export const metadata: Metadata = { title: "Preguntas | Capit@l Humano" };

export default function PaginaPreguntas() {
  return <PantallaBusquedaPregunta />;
}
