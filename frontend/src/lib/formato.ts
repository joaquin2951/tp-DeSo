/** Formatos para mostrar datos en pantalla. */
const PUNTAJE = new Intl.NumberFormat("es-AR", { maximumFractionDigits: 2 });


export function formatearPuntaje(puntaje: number): string {
  return PUNTAJE.format(puntaje);
}

/**
 * Convierte lo que escribe el usuario en un puntaje
 */
export function leerPuntaje(texto: string): number | null {
  const limpio = texto.trim().replace(",", ".");
  if (!/^\d{1,2}(\.\d{1,2})?$/.test(limpio)) return null;
  const valor = Number(limpio);
  return valor >= 0 && valor <= 10 ? valor : null;
}
