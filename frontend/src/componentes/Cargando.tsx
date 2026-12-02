/** Indicador de carga. Con pantallaCompleta ocupa toda la ventana (mientras se lee la sesión). */
export function Cargando({ texto = "Cargando…", pantallaCompleta = false }: {
  texto?: string;
  pantallaCompleta?: boolean;
}) {
  return (
    <div className={pantallaCompleta ? "cargando cargando-pantalla" : "cargando"} role="status">
      <span className="cargando-circulo" aria-hidden="true" />
      <span>{texto}</span>
    </div>
  );
}
