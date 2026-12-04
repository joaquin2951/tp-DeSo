/** Fin del cuestionario */
export function CuestionarioFinalizado({ aviso, onAceptar }: { aviso?: string; onAceptar: () => void }) {
  return (
    <div className="panel panel-cuestionario panel-final" role="status">
      <span className="icono-final" aria-hidden="true">✔</span>
      <h1 className="titulo">Cuestionario Finalizado</h1>
      {aviso && <p className="alerta alerta-info">{aviso}</p>}
      <p className="subtitulo">¡Gracias por su tiempo!</p>
      <button type="button" className="btn btn-primario" onClick={onAceptar} autoFocus>Aceptar</button>
    </div>
  );
}
