import { api } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type {CompetenciaDTO, CompetenciaRequest} from "@/tipos/api";

/** Competencias activas. Con nombre, filtra por coincidencia parcial. */
export function buscarCompetencias(nombre?: string): Promise<CompetenciaDTO[]> {
  return api.get<CompetenciaDTO[]>(conConsulta("/api/competencias", { nombre }));
}

/** Una competencia activa, para cargar el formulario de modificación. */
export function obtenerCompetencia(codigo: number): Promise<CompetenciaDTO>{
  return api.get<CompetenciaDTO>(`/api/competencias/${codigo}`);
}


export function altaCompetencia(datos: CompetenciaRequest ): Promise<CompetenciaDTO>{
  return api.post<CompetenciaDTO>("/api/competencias", datos);

}


/** Modifica una competencia. El código sale de la ruta; el del cuerpo se ignora. */
export function modificarCompetencia(codigo: number, datos: CompetenciaRequest): Promise<CompetenciaDTO>{
  return api.put<CompetenciaDTO>(`/api/competencias/${codigo}`, datos);

}

/** Baja lógica de una competencia. */
export function bajaCompetencia(codigo: number): Promise<void>{
  return api.delete(`/api/competencias/${codigo}`);
}