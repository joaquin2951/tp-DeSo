import { api } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type { OpcionDeRespuestaDTO, OpcionDeRespuestaRequest } from "@/tipos/api";

/** Endpoints de OpcionRespuestaController */

const BASE = "/api/opciones-respuesta";

/** Opciones activas; el nombre filtra por coincidencia parcial. */
export function buscarOpcionesDeRespuesta(nombre = ""): Promise<OpcionDeRespuestaDTO[]> {
  return api.get<OpcionDeRespuestaDTO[]>(conConsulta(BASE, { nombre }));
}

/** 404 si no existe o está dada de baja. */
export function obtenerOpcionDeRespuesta(id: number): Promise<OpcionDeRespuestaDTO> {
  return api.get<OpcionDeRespuestaDTO>(`${BASE}/${id}`);
}

/** 201. 400 por los ítems, 409 si el nombre ya existe. */
export function altaOpcionDeRespuesta(datos: OpcionDeRespuestaRequest): Promise<OpcionDeRespuestaDTO> {
  return api.post<OpcionDeRespuestaDTO>(BASE, datos);
}

/** El nombre no cambia. 409 si la usan preguntas y se reordenaron los ítems. */
export function modificarOpcionDeRespuesta(id: number, datos: OpcionDeRespuestaRequest): Promise<OpcionDeRespuestaDTO> {
  return api.put<OpcionDeRespuestaDTO>(`${BASE}/${id}`, datos);
}

/** 204. 409 si la usan preguntas activas. */
export function bajaOpcionDeRespuesta(id: number): Promise<void> {
  return api.delete(`${BASE}/${id}`);
}
