"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { Cargando } from "@/componentes/Cargando";
import { mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { obtenerOpcionDeRespuesta } from "@/servicios/opcionesDeRespuesta";
import type { OpcionDeRespuestaDTO } from "@/tipos/api";
import { FormularioOpcion } from "../_componentes/FormularioOpcion";

/** Busca la opción de la URL y abre el formulario con sus datos. */
export function ModificarOpcion() {
  const { id } = useParams<{ id: string }>();
  const idValido = /^\d{1,9}$/.test(id);
  const [opcion, setOpcion] = useState<OpcionDeRespuestaDTO | null>(null);
  const [carga, setCarga] = useState(0);
  const [errorApi, setErrorApi] = useState<string | null>(null);
  const error = idValido ? errorApi : `No existe la opción de respuesta ${id}`;

  useEffect(() => {
    if (!idValido) return;
    let vigente = true;
    obtenerOpcionDeRespuesta(Number(id))
      .then((o) => {
        if (!vigente) return;
        setOpcion(o);
        setCarga((n) => n + 1);
      })
      .catch((e) => { if (vigente) setErrorApi(mensajeDeError(e)); });
    return () => { vigente = false; };
  }, [id, idValido]);

  if (error) {
    return (
      <div className="formulario">
        <Alerta mensaje={error} />
        <Link href={RUTAS.opcionesDeRespuesta} className="enlace-volver">❮ Volver al listado</Link>
      </div>
    );
  }
  if (!opcion) return <Cargando texto="Cargando opción de respuesta…" />;
  return <FormularioOpcion key={carga} inicial={opcion} />;
}
