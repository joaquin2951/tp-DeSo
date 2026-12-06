/** Formatos para mostrar datos en pantalla */

const PUNTAJE = new Intl.NumberFormat("es-AR", { maximumFractionDigits: 2 });


export function formatearPuntaje(puntaje: number): string {
  return PUNTAJE.format(puntaje);
}


export function leerPuntaje(texto: string): number | null {
  const limpio = texto.trim().replace(",", ".");
  if (!/^\d{1,2}(\.\d{1,2})?$/.test(limpio)) return null;
  const valor = Number(limpio);
  return valor >= 0 && valor <= 10 ? valor : null;
}

const FECHA_HORA = new Intl.DateTimeFormat("es-AR", {
  day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false,
});


export function formatearFechaHora(iso: string): string {
  return FECHA_HORA.format(new Date(iso)).replace(",", "");
}


export function formatearDuracion(segundos: number): string {
  const s = Math.max(0, Math.floor(segundos));
  const horas = Math.floor(s / 3600);
  const minutos = Math.floor((s % 3600) / 60);
  const resto = String(s % 60).padStart(2, "0");
  return horas > 0
    ? `${horas}:${String(minutos).padStart(2, "0")}:${resto}`
    : `${String(minutos).padStart(2, "0")}:${resto}`;
}

/** "2026-12-05" -> "05/12/2026" y null -> "-" */
export function formatearFecha(iso: string | null | undefined): string {
  if (!iso) return "-";
  const [anio, mes, dia] = iso.split("-");
  return `${dia}/${mes}/${anio}`;
}


export function formatearDecimal(valor: number, conSigno = false): string {
  const texto = new Intl.NumberFormat("es-AR", { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(valor);
  return conSigno && valor > 0 ? `+${texto}` : texto;
}
