import { api } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type { AltaPreguntaRequest, ModificarPreguntaRequest, PreguntaDTO } from "@/tipos/api";

/** Endpoints de PreguntaController */

const BASE = "/api/preguntas";

export interface FiltrosPregunta {
  competencia?: number;
  factor?: number;
  nombre?: string;
}

/** Preguntas activas */
export function buscarPreguntas(filtros: FiltrosPregunta): Promise<PreguntaDTO[]> {
  return api.get<PreguntaDTO[]>(conConsulta(BASE, { ...filtros }));
}


export function obtenerPregunta(id: number): Promise<PreguntaDTO> {
  return api.get<PreguntaDTO>(`${BASE}/${id}`);
}


export function altaPregunta(datos: AltaPreguntaRequest): Promise<PreguntaDTO> {
  return api.post<PreguntaDTO>(BASE, datos);
}


export function modificarPregunta(id: number, datos: ModificarPreguntaRequest): Promise<PreguntaDTO> {
  return api.put<PreguntaDTO>(`${BASE}/${id}`, datos);
}


export function bajaPregunta(id: number): Promise<void> {
  return api.delete(`${BASE}/${id}`);
}


export interface FactorDeCompetencia {
  codigo: number;
  nombre: string;
  codigoCompetencia: number;
}


export function buscarFactoresDeCompetencia(codigoCompetencia: number): Promise<FactorDeCompetencia[]> {
  return api.get<FactorDeCompetencia[]>(conConsulta("/api/factores", { competencia: codigoCompetencia }));
}
