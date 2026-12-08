import { api } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type { FiltrosFactor, FactorDTO, FactorRequest } from "@/tipos/api";

/**
 * Endpoints de FactorController. 
*/

/** Factores que cumplen los filtros */
export function buscarFactores(filtros: FiltrosFactor = {}): Promise<FactorDTO[]> {
  return api.get<FactorDTO[]>(conConsulta("/api/factores", { ...filtros }));
}

/** Números de orden que se pueden elegir en el formulario */
export function obtenerOrdenesPosibles(codigoCompetencia: number, alta = "true"): Promise<number[]> {
  return api.get<number[]>(conConsulta("/api/factores/ordenes", { competencia: codigoCompetencia, alta }),);
}

/** Obtener un factor por su código */
export function obtenerFactor(codigo: number): Promise<FactorDTO> {
  return api.get<FactorDTO>(`/api/factores/${codigo}`);
}

export function altaFactor(datos: FactorRequest): Promise<FactorDTO> {
    return api.post<FactorDTO>("/api/factores", datos);
}

export function modificarFactor(codigo: number, datos: FactorRequest): Promise<FactorDTO> {
    return api.put<FactorDTO>(`/api/factores/${codigo}`, datos);
}

export function bajaFactor(codigo: number): Promise<void> {
    return api.delete(`/api/factores/${codigo}`);
}