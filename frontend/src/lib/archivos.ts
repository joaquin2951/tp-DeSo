import type { ArchivoDescargado } from "@/lib/api";


/** Descarga el archivo en la PC del usuario */
export function guardarArchivo(archivo: ArchivoDescargado): void {
  const url = URL.createObjectURL(archivo.contenido);
  const enlace = document.createElement("a");
  enlace.href = url;
  enlace.download = archivo.nombre;
  document.body.appendChild(enlace);
  enlace.click();
  enlace.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 30_000);
}

/**
 * Para imprimir un reporte HTML de la API.
 */
export interface PestaniaDeImpresion {
  mostrar(archivo: ArchivoDescargado): void;
  cerrar(): void;
}

export function abrirPestaniaParaImprimir(): PestaniaDeImpresion {
  const ventana = window.open("", "_blank");
  if (ventana) {
    ventana.document.title = "Preparando reporte…";
    ventana.document.body.textContent = "Preparando el reporte para imprimir…";
  }
  return {
    mostrar(archivo) {
      if (!ventana || ventana.closed) {
        guardarArchivo(archivo); // bloqueada o cerrada por el usuario
        return;
      }
      const url = URL.createObjectURL(archivo.contenido);
      ventana.location.href = url; 
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000);
    },
    cerrar() {
      ventana?.close();
    },
  };
}
