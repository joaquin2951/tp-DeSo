export function conConsulta(ruta: string, parametros: Record<string, string | number | undefined | null>): string {
  const consulta = new URLSearchParams();
  for (const [clave, valor] of Object.entries(parametros)) {
    if (valor !== undefined && valor !== null && String(valor).trim() !== "") {
      consulta.set(clave, String(valor).trim());
    }
  }
  const texto = consulta.toString();
  return texto ? `${ruta}?${texto}` : ruta;
}
