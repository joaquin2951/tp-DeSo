import { api } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type { CompetenciaDTO } from "@/tipos/api";

/** Competencias activas. Con nombre, filtra por coincidencia parcial. */
export function buscarCompetencias(nombre?: string): Promise<CompetenciaDTO[]> {
  return api.get<CompetenciaDTO[]>(conConsulta("/api/competencias", { nombre }));
}
