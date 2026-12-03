"use client";

import { useEffect, useRef } from "react";

/**
 * Ventana de confirmación (por ejemplo, antes de dar de baja). Usa el <dialog> del navegador,
 * que ya resuelve el fondo oscuro, el foco y cerrar con Escape.
 */
export function ModalConfirmacion({ abierto, titulo, mensaje, textoConfirmar = "Confirmar", peligroso = false,
                                    onConfirmar, onCancelar }: {
  abierto: boolean;
  titulo: string;
  mensaje: string;
  textoConfirmar?: string;
  /** Botón rojo (para bajas). */
  peligroso?: boolean;
  onConfirmar: () => void;
  onCancelar: () => void;
}) {
  const dialogo = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const d = dialogo.current;
    if (!d) return;
    if (abierto && !d.open) d.showModal();
    if (!abierto && d.open) d.close();
  }, [abierto]);

  return (
    <dialog ref={dialogo} className="modal" onCancel={onCancelar} aria-labelledby="modal-titulo">
      <h2 id="modal-titulo" className="modal-titulo">{titulo}</h2>
      <p className="modal-mensaje">{mensaje}</p>
      <div className="modal-acciones">
        <button type="button" className="btn btn-cancelar" onClick={onCancelar}>Cancelar</button>
        <button type="button" className={peligroso ? "btn btn-peligro" : "btn btn-primario"} onClick={onConfirmar}>
          {textoConfirmar}
        </button>
      </div>
    </dialog>
  );
}
