import type { ArchivoDescargado } from "@/lib/api";

/**
 *  guardarArchivo: lo descarga en la PC con su nombre
 *  imprimir: abre la página en otra pestaña
 */

/** Descarga el archivo en la PC del usuario, con el nombre que mandó la API. */
export function guardarArchivo(archivo: ArchivoDescargado): void {
  const url = URL.createObjectURL(archivo.contenido);
  const enlace = document.createElement("a");
  enlace.href = url;
  enlace.download = archivo.nombre;
  document.body.appendChild(enlace);
  enlace.click();
  enlace.remove();
  // se libera después: algunos navegadores todavía están leyendo la URL cuando click() vuelve
  window.setTimeout(() => URL.revokeObjectURL(url), 30_000);
}

/**
 * Para imprimir un reporte HTML
 */
export interface PestaniaDeImpresion {
  /** Carga el archivo en la pestaña. Si el navegador la bloqueó igual, descarga el archivo. */
  mostrar(archivo: ArchivoDescargado): void;
  /** Cierra la pestaña */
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
        guardarArchivo(archivo); // bloqueada o cerrada por el usuario: al menos queda descargado
        return;
      }
      const url = URL.createObjectURL(archivo.contenido);
      ventana.location.href = url; // la página del reporte llama a window.print() al cargarse
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000);
    },
    cerrar() {
      ventana?.close();
    },
  };
}
