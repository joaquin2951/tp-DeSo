"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { obtenerPuesto } from "@/servicios/puestos";
import type { PuestoDTO } from "@/tipos/api";
import { FormularioPuesto } from "../_componentes/FormularioPuesto";

/** Busca el puesto de la URL y abre el formulario con sus datos. */
export function ModificarPuesto() {
  const { codigo } = useParams<{ codigo: string }>();
  const codigoValido = /^\d{1,9}$/.test(codigo);
  const [puesto, setPuesto] = useState<PuestoDTO | null>(null);
  const [carga, setCarga] = useState(0);
  const [errorApi, setErrorApi] = useState<string | null>(null);
  const error = codigoValido ? errorApi : `No existe el puesto ${codigo}`;

  useEffect(() => {
    if (!codigoValido) return;
    let vigente = true; // si cambia la URL antes de que responda, se descarta la respuesta vieja
    obtenerPuesto(Number(codigo))
      .then((p) => {
        if (!vigente) return;
        setPuesto(p);
        setCarga((n) => n + 1);
      })
      .catch((e) => { if (vigente) setErrorApi(mensajeDeError(e)); });
    return () => { vigente = false; };
  }, [codigo, codigoValido]);

  if (error) {
    return (
      <div className="formulario">
        <Alerta mensaje={error} />
        <Link href={RUTAS.puestos} className="enlace-volver">❮ Volver al listado</Link>
      </div>
    );
  }
  if (!puesto) return <Cargando texto="Cargando puesto…" />;
  return <FormularioPuesto key={carga} inicial={puesto} />;
}
