import { api } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type { FiltrosPuesto, PuestoDTO, PuestoRequest } from "@/tipos/api";

/**
 * Endpoints de PuestoController. 
*/

/** Puestos activos que cumplen los filtros */
export function buscarPuestos(filtros: FiltrosPuesto = {}): Promise<PuestoDTO[]> {
  return api.get<PuestoDTO[]>(conConsulta("/api/puestos", { ...filtros }));
}

/** Empresas que tienen puestos activos */
export function obtenerEmpresas(): Promise<string[]> {
  return api.get<string[]>("/api/puestos/empresas");
}

/** Un puesto activo, para cargar el formulario de modificacion */
export function obtenerPuesto(codigo: number): Promise<PuestoDTO> {
  return api.get<PuestoDTO>(`/api/puestos/${codigo}`);
}

/** Alta de puesto */
export function altaPuesto(datos: PuestoRequest): Promise<PuestoDTO> {
  return api.post<PuestoDTO>("/api/puestos", datos);
}

/** Modificar puesto */
export function modificarPuesto(codigo: number, datos: PuestoRequest): Promise<PuestoDTO> {
  return api.put<PuestoDTO>(`/api/puestos/${codigo}`, datos);
}

/** Baja de puesto */
export function bajaPuesto(codigo: number): Promise<void> {
  return api.delete(`/api/puestos/${codigo}`);
}
