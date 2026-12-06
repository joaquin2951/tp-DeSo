"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { obtenerCompetencia } from "@/servicios/competencias";
import type { CompetenciaDTO } from "@/tipos/api";
import { FormularioCompetencia } from "../_componentes/FormularioCompetencia";

/** Busca la Competencia de la URL y abre el formulario con sus datos. */
export function ModificarCompetencia() {
  const { codigo } = useParams<{ codigo: string }>();
  const codigoValido = /^\d{1,9}$/.test(codigo);
  const [competencia, setCompetencia] = useState<CompetenciaDTO | null>(null);
  const [carga, setCarga] = useState(0);
  const [errorApi, setErrorApi] = useState<string | null>(null);
  const error = codigoValido ? errorApi : `No existe la Competencia ${codigo}`;

  useEffect(() => {
    if (!codigoValido) return;
    let vigente = true; // si cambia la URL antes de que responda, se descarta la respuesta vieja
    obtenerCompetencia(Number(codigo))
      .then((p) => {
        if (!vigente) return;
        setCompetencia(p);
        setCarga((n) => n + 1);
      })
      .catch((e) => { if (vigente) setErrorApi(mensajeDeError(e)); });
    return () => { vigente = false; };
  }, [codigo, codigoValido]);

  if (error) {
    return (
      <div className="formulario">
        <Alerta mensaje={error} />
        <Link href={RUTAS.competencias} className="enlace-volver">❮ Volver al listado</Link>
      </div>
    );
  }
  if (!competencia) return <Cargando texto="Cargando Competencia…" />;
  return <FormularioCompetencia key={carga} inicial={competencia} />;
}
