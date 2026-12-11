"use client";

import { api } from "@/lib/api";
import { ResultadoImportacion } from "@/tipos/api";

/** Envía el archivo al backend para importar candidatos. */
export function importarCandidatos(archivo: File) {
  const formData = new FormData();
  formData.append("archivo", archivo);
  return api.post<ResultadoImportacion>("/api/candidatos/importacion", formData);
}