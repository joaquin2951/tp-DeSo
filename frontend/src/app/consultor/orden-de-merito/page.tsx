import type { Metadata } from "next";
import { PantallaOrdenDeMerito } from "./_componentes/PantallaOrdenDeMerito";

export const metadata: Metadata = { title: "Orden de mérito | Capit@l Humano" };

/** Emitir orden de merritto */
export default function PaginaOrdenDeMerito() {
  return <PantallaOrdenDeMerito />;
}
