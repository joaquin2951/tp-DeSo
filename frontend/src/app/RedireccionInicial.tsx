"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { Cargando } from "@/componentes/Cargando";
import { RUTAS, rutaDeInicio } from "@/lib/rutas";
import { useSesion } from "@/lib/sesion";

/** "/" no tiene pantalla propia: manda al login o a la pantalla de inicio del rol. */
export function RedireccionInicial() {
  const sesion = useSesion();
  const router = useRouter();

  useEffect(() => {
    if (sesion === undefined) return;
    router.replace(sesion ? rutaDeInicio(sesion.rol) : RUTAS.login);
  }, [sesion, router]);

  return <Cargando pantallaCompleta />;
}
