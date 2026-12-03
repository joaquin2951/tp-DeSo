"use client";

import { iniciales, useSesion } from "@/lib/sesion";

/** Barra superior. Si hay sesión, muestra el rol y las iniciales del usuario (como PantallaPrincipal). */
export function Encabezado() {
  const sesion = useSesion();
  return (
    <header className="encabezado">
      <span className="encabezado-titulo">Capit@l Humano — Sistema de Evaluación de Perfiles</span>
      {sesion && (
        <div className="encabezado-usuario">
          <span className="encabezado-rol">{sesion.rol}</span>
          <span className="encabezado-nombre">{sesion.nombre} {sesion.apellido}</span>
          <span className="avatar" aria-hidden="true">{iniciales(sesion)}</span>
        </div>
      )}
    </header>
  );
}
