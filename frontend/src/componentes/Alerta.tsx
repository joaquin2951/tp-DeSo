/**
 * Mensaje para el usuario: errores de la API, confirmaciones, avisos.
 * Reemplaza a los Alert de JavaFX, pero dentro de la pantalla en lugar de una ventana emergente.
 */
export type TipoAlerta = "error" | "exito" | "info";

export function Alerta({ tipo = "error", mensaje, onCerrar }: {
  tipo?: TipoAlerta;
  mensaje: string;
  onCerrar?: () => void;
}) {
  return (
    <div className={`alerta alerta-${tipo}`} role={tipo === "error" ? "alert" : "status"}>
      <span>{mensaje}</span>
      {onCerrar && (
        <button type="button" className="alerta-cerrar" onClick={onCerrar} aria-label="Cerrar mensaje">
          ×
        </button>
      )}
    </div>
  );
}
