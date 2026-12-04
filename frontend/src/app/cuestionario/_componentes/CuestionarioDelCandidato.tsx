"use client";

import { useSesion } from "@/lib/sesion";
import { PantallaCuestionario } from "./PantallaCuestionario";


export function CuestionarioDelCandidato() {
  const sesion = useSesion();
  return <PantallaCuestionario key={sesion?.token ?? "sin-sesion"} />;
}
