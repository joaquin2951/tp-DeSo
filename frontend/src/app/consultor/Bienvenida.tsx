"use client";

import { useSesion } from "@/lib/sesion";

export function Bienvenida() {
  const sesion = useSesion();
  return <h1 className="titulo">Bienvenido{sesion ? `, ${sesion.nombre}` : ""}</h1>;
}
