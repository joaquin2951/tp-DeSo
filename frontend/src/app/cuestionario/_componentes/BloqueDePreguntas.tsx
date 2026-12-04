"use client";

import { useEffect, useRef, useState } from "react";
import { Alerta } from "@/componentes/Alerta";
import { ErrorDeApi, mensajeDeError } from "@/lib/api";
import { formatearDuracion } from "@/lib/formato";
import { responderBloque } from "@/servicios/cuestionario";
import type { BloqueCuestionarioDTO } from "@/tipos/api";

const MSG26_01 = "Complete todas las preguntas antes de continuar con el cuestionario";
const SEGUNDOS_DE_ALERTA = 60; // en el último minuto el reloj se pone en rojo


export function BloqueDePreguntas({ bloque, vence, aviso, onSiguiente, onUltimoRespondido, onTiempoAgotado,
                                    onCuestionarioNoDisponible }: {
  bloque: BloqueCuestionarioDTO;
  vence: number;
  aviso?: string;
  onSiguiente: (siguiente: BloqueCuestionarioDTO) => void;
  onUltimoRespondido: () => void;
  onTiempoAgotado: () => void;
  onCuestionarioNoDisponible: (error: unknown) => void;
}) {
  const [respuestas, setRespuestas] = useState<Record<number, number>>({});
  const [intentoEnviar, setIntentoEnviar] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [avisoVisible, setAvisoVisible] = useState(aviso);
  const [ahora, setAhora] = useState(() => Date.now());
  const segundosRestantes = Math.max(0, Math.ceil((vence - ahora) / 1000));

  const alAgotarse = useRef(onTiempoAgotado);
  useEffect(() => {
    alAgotarse.current = onTiempoAgotado;
  });

  useEffect(() => {
    const intervalo = window.setInterval(() => {
      const actual = Date.now();
      setAhora(actual);
      if (actual >= vence) {
        window.clearInterval(intervalo);
        alAgotarse.current(); // cierra el cuestionario (queda INCOMPLETO si faltaban bloques)
      }
    }, 1000);
    return () => window.clearInterval(intervalo);
  }, [vence]);

  //Aviso antes de salir
  useEffect(() => {
    const avisar = (e: BeforeUnloadEvent) => e.preventDefault();
    window.addEventListener("beforeunload", avisar);
    return () => window.removeEventListener("beforeunload", avisar);
  }, []);

  const pendientes = bloque.preguntas.filter((p) => respuestas[p.idBloquePregunta] === undefined);

  function elegir(idBloquePregunta: number, idOpcion: number) {
    setRespuestas((prev) => ({ ...prev, [idBloquePregunta]: idOpcion }));
  }

  async function siguiente() {
    setError(null);
    setAvisoVisible(undefined);
    setIntentoEnviar(true);
    if (pendientes.length > 0) {
      // la API también lo controla, pero así se avisa sin esperar la respuesta
      document.getElementById(`pregunta-${pendientes[0].idBloquePregunta}`)?.scrollIntoView({ block: "center" });
      return;
    }

    setEnviando(true);
    try {
      const resultado = await responderBloque(
        bloque.numeroBloque,
        Object.entries(respuestas).map(([idBloquePregunta, idOpcion]) => ({
          idBloquePregunta: Number(idBloquePregunta),
          idOpcion,
        })),
      );
      if (resultado.preguntasSinResponder) {
        setError(MSG26_01);
      } else if (resultado.siguienteBloque) {
        onSiguiente(resultado.siguienteBloque);
      } else {
        onUltimoRespondido();
      }
    } catch (e) {
      if (e instanceof ErrorDeApi && e.estado === 409) {
        onCuestionarioNoDisponible(e); // por ejemplo, se terminó el tiempo según la API
        return;
      }
      setError(mensajeDeError(e));
    } finally {
      setEnviando(false);
    }
  }

  const progreso = ((bloque.numeroBloque - 1) / bloque.totalBloques) * 100;
  const pocoTiempo = segundosRestantes <= SEGUNDOS_DE_ALERTA;

  return (
    <div className="cuestionario">
      <div className="barra-cuestionario">
        <div className="barra-bloque">
          <span className="barra-bloque-texto">Bloque {bloque.numeroBloque} de {bloque.totalBloques}</span>
          <div className="progreso" role="progressbar" aria-label="Avance del cuestionario"
               aria-valuemin={0} aria-valuemax={bloque.totalBloques} aria-valuenow={bloque.numeroBloque - 1}>
            <div className="progreso-relleno" style={{ width: `${progreso}%` }} />
          </div>
        </div>
        <span className={pocoTiempo ? "reloj reloj-alerta" : "reloj"} role="timer"
              aria-label={`Tiempo restante: ${formatearDuracion(segundosRestantes)}`}>
          Tiempo restante {formatearDuracion(segundosRestantes)}
        </span>
      </div>

      {avisoVisible && <Alerta tipo="exito" mensaje={avisoVisible} onCerrar={() => setAvisoVisible(undefined)} />}
      {intentoEnviar && pendientes.length > 0 && <Alerta mensaje={MSG26_01} />}
      {error && <Alerta mensaje={error} onCerrar={() => setError(null)} />}

      {bloque.preguntas.map((pregunta) => {
        const pendiente = intentoEnviar && respuestas[pregunta.idBloquePregunta] === undefined;
        return (
          <fieldset key={pregunta.idBloquePregunta} id={`pregunta-${pregunta.idBloquePregunta}`}
                    className={pendiente ? "pregunta pregunta-pendiente" : "pregunta"}>
            <legend className="pregunta-texto">{pregunta.orden}. {pregunta.texto}</legend>
            {pregunta.descripcion && <p className="pregunta-descripcion">{pregunta.descripcion}</p>}
            <div className="opciones">
              {pregunta.opciones.map((opcion) => (
                <label key={opcion.idOpcion} className="opcion">
                  <input type="radio" name={`pregunta-${pregunta.idBloquePregunta}`} value={opcion.idOpcion}
                         checked={respuestas[pregunta.idBloquePregunta] === opcion.idOpcion}
                         onChange={() => elegir(pregunta.idBloquePregunta, opcion.idOpcion)} />
                  <span>{opcion.descripcion}</span>
                </label>
              ))}
            </div>
            {pendiente && <span className="campo-error">Falta responder esta pregunta.</span>}
          </fieldset>
        );
      })}

      <div className="acciones">
        <button type="button" className="btn btn-primario" onClick={siguiente} disabled={enviando}>
          {enviando ? "Guardando…" : bloque.esUltimoBloque ? "Finalizar ✔" : "Siguiente bloque ➔"}
        </button>
      </div>
    </div>
  );
}
