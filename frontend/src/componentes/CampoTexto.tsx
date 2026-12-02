import { useId, type InputHTMLAttributes } from "react";

/**
 * Campo de formulario: etiqueta + input + mensaje de error.
 * El error suele venir de ErrorDeApi.campos[nombreDelCampo] (validación del backend) o de la validación local.
 */
export function CampoTexto({ etiqueta, error, className, ...props }: {
  etiqueta: string;
  error?: string;
} & InputHTMLAttributes<HTMLInputElement>) {
  const id = useId();
  const idError = `${id}-error`;
  return (
    <div className="campo">
      <label htmlFor={id} className="campo-etiqueta">{etiqueta}</label>
      <input
        id={id}
        className={`campo-input${error ? " campo-input-error" : ""}${className ? ` ${className}` : ""}`}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? idError : undefined}
        {...props}
      />
      {error && <span id={idError} className="campo-error">{error}</span>}
    </div>
  );
}
