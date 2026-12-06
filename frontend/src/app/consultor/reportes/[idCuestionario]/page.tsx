import { Suspense } from "react";
import type { Metadata } from "next";
import { Cargando } from "@/componentes/Cargando";
import { ReporteDeCandidato } from "./ReporteDeCandidato";

export const metadata: Metadata = { title: "Reporte de candidato | Capit@l Humano" };

/** Reporte comparativo de un candidato: /consultor/reportes/15 */
export default function PaginaReporteDeCandidato() {
  // El id sale de la URL: con Cache Components, leerlo exige un Suspense (igual que en puestos/[codigo])
  return (
    <Suspense fallback={<Cargando />}>
      <ReporteDeCandidato />
    </Suspense>
  );
}
