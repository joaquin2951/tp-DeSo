"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { obtenerFactor } from "@/servicios/factores";
import type { FactorDTO } from "@/tipos/api";
import { FormularioFactor } from "../_componentes/FormularioFactor";

/** Busca el factor de la URL y abre el formulario con sus datos. */
export function ModificarFactor() {
  const { codigo } = useParams<{ codigo: string }>();
  const codigoValido = /^\d{1,9}$/.test(codigo);
  const [factor, setFactor] = useState<FactorDTO | null>(null);
  const [carga, setCarga] = useState(0);
  const [errorApi, setErrorApi] = useState<string | null>(null);
  const error = codigoValido ? errorApi : `No existe el factor ${codigo}`;

  useEffect(() => {
    if (!codigoValido) return;
    let vigente = true; // si cambia la URL antes de que responda, se descarta la respuesta vieja
    obtenerFactor(Number(codigo))
      .then((f) => {
        if (!vigente) return;
        setFactor(f);
        setCarga((n) => n + 1);
      })
      .catch((e) => { if (vigente) setErrorApi(mensajeDeError(e)); });
    return () => { vigente = false; };
  }, [codigo, codigoValido]);

  if (error) {
    return (
      <div className="formulario">
        <Alerta mensaje={error} />
        <Link href={RUTAS.factores} className="enlace-volver">❮ Volver al listado</Link>
      </div>
    );
  }
  if (!factor) return <Cargando texto="Cargando factor…" />;
  return <FormularioFactor key={carga} inicial={factor} />;
}
