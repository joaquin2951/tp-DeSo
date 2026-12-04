import type { CuestionarioDTO } from "@/tipos/api";

export function Instrucciones({ cuestionario, enviando, onAceptar, onCancelar }: {
  cuestionario: CuestionarioDTO;
  enviando: boolean;
  onAceptar: () => void;
  onCancelar: () => void;
}) {
  // Si le queda menos que el tiempo total, ya lo había empezado
  const yaIniciado = cuestionario.segundosRestantes < cuestionario.tiempoMaximoMinutos * 60;
  const minutosRestantes = Math.max(1, Math.floor(cuestionario.segundosRestantes / 60));

  return (
    <div className="panel panel-cuestionario">
      <h1 className="titulo">Cuestionario</h1>
      <p className="cuestionario-lapso">
        Responda las preguntas a continuación en un lapso de <strong>{cuestionario.tiempoMaximoMinutos} minutos</strong>.
      </p>

      {cuestionario.textoInstrucciones && (
        <div className="cuestionario-instrucciones">{cuestionario.textoInstrucciones}</div>
      )}

      {yaIniciado && (
        <p className="alerta alerta-info">
          Ya había iniciado este cuestionario: le quedan aproximadamente {minutosRestantes} minutos.
        </p>
      )}

      <div className="acciones">
        <button type="button" className="btn btn-cancelar" onClick={onCancelar} disabled={enviando}>Cancelar</button>
        <button type="button" className="btn btn-primario" onClick={onAceptar} disabled={enviando} autoFocus>
          {enviando ? "Preparando…" : yaIniciado ? "Continuar" : "Comenzar"}
        </button>
      </div>
    </div>
  );
}
