"use client";

import { useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { cerrarSesion, consumirMotivoDeCierre, useSesion } from "@/lib/sesion";
import { RUTAS, rutaDeInicio } from "@/lib/rutas";
import type { Rol } from "@/tipos/api";
import { Cargando } from "@/componentes/Cargando";

/**
 * Envuelve las pantallas que necesitan sesión (se usa en los layout de /consultor y /cuestionario).
 *   - Sin sesión (o token vencido): manda al login.
 *   - Con sesión de otro rol: manda a la pantalla de inicio de su rol.
 *   - Cuando llega la hora de vencimiento del token: cierra la sesión.
 *
 * Es solo comodidad para el usuario: la seguridad real la hace la API, que rechaza cualquier pedido
 * sin token válido o con un rol que no corresponde (InterceptorDeAutenticacion).
 */
export function RutaProtegida({ rol, children }: { rol: Rol; children: ReactNode }) {
  const sesion = useSesion();
  const router = useRouter();

  useEffect(() => {
    if (sesion === undefined) return; // todavía no se leyó
    if (sesion === null) {
      const motivo = consumirMotivoDeCierre();
      router.replace(motivo ? `${RUTAS.login}?motivo=${motivo}` : RUTAS.login);
    } else if (sesion.rol !== rol) {
      router.replace(rutaDeInicio(sesion.rol));
    }
  }, [sesion, rol, router]);

  // Cierre automático al vencer el token
  useEffect(() => {
    if (!sesion) return;
    const restante = new Date(sesion.expiraEn).getTime() - Date.now();
    const temporizador = window.setTimeout(() => cerrarSesion("expirada"), Math.max(0, restante));
    return () => window.clearTimeout(temporizador);
  }, [sesion]);

  if (!sesion || sesion.rol !== rol) {
    return <Cargando pantallaCompleta />;
  }
  return <>{children}</>;
}
