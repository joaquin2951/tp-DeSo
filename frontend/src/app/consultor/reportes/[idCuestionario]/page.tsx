import { Suspense } from "react";
import type { Metadata } from "next";
import { Cargando } from "@/componentes/Cargando";
import { ReporteDeCandidato } from "./ReporteDeCandidato";

export const metadata: Metadata = { title: "Reporte de candidato | Capit@l Humano" };

/** Reporte comparativo de un candidato */
export default function PaginaReporteDeCandidato() {
  return (
    <Suspense fallback={<Cargando />}>
      <ReporteDeCandidato />
    </Suspense>
  );
}
