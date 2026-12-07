"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { obtenerPregunta } from "@/servicios/preguntas";
import type { PreguntaDTO } from "@/tipos/api";
import { FormularioPregunta } from "../_componentes/FormularioPregunta";

/** Busca la opción de la URL y abre el formulario con sus datos. */
export function ModificarPregunta() {
  const { id } = useParams<{ id: string }>();
  const idValido = /^\d{1,9}$/.test(id);
  const [pregunta, setPregunta] = useState<PreguntaDTO | null>(null);
  const [carga, setCarga] = useState(0);
  const [errorApi, setErrorApi] = useState<string | null>(null);
  const error = idValido ? errorApi : `No existe la pregunta ${id}`;

  useEffect(() => {
    if (!idValido) return;
    let vigente = true;
    obtenerPregunta(Number(id))
      .then((p) => {
        if (!vigente) return;
        setPregunta(p);
        setCarga((n) => n + 1);
      })
      .catch((e) => { if (vigente) setErrorApi(mensajeDeError(e)); });
    return () => { vigente = false; };
  }, [id, idValido]);

  if (error) {
    return (
      <div className="formulario">
        <Alerta mensaje={error} />
        <Link href={RUTAS.preguntas} className="enlace-volver">❮ Volver al listado</Link>
      </div>
    );
  }
  if (!pregunta) return <Cargando texto="Cargando pregunta…" />;
  return <FormularioPregunta key={carga} inicial={pregunta} />;
}
