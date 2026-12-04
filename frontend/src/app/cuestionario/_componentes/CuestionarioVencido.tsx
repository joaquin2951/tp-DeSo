import { formatearFechaHora } from "@/lib/formato";
import type { CuestionarioDTO } from "@/tipos/api";

/** Al ingresar, el cuestionario ya estaba vencido: INCOMPLETO o SIN_CONTESTAR */
export function CuestionarioVencido({ cuestionario, onSalir }: { cuestionario: CuestionarioDTO; onSalir: () => void }) {
  const fecha = cuestionario.fechaReferencia ? formatearFechaHora(cuestionario.fechaReferencia) : "-";
  const mensaje = cuestionario.estado === "SIN_CONTESTAR"
    ? `Ha excedido el límite de tiempo para empezar el cuestionario. Fecha límite: ${fecha}`
    : `Se excedió el límite de tiempo de su último intento del cuestionario. Fecha de realización: ${fecha}`;

  return (
    <div className="panel panel-cuestionario" role="alert">
      <h1 className="titulo">Cuestionario vencido</h1>
      <p className="alerta alerta-error">{mensaje}</p>
      <div className="acciones">
        <button type="button" className="btn btn-cancelar" onClick={onSalir} autoFocus>Salir</button>
      </div>
    </div>
  );
}
