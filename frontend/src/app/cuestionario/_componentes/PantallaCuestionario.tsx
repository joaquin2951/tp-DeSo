"use client";

import { useEffect, useRef, useState } from "react";
import { ErrorDeApi, mensajeDeError } from "@/lib/api";
import { cerrarSesion } from "@/lib/sesion";
import { finalizarCuestionario, ingresarAlCuestionario, iniciarCuestionario } from "@/servicios/cuestionario";
import type { BloqueCuestionarioDTO, CuestionarioDTO } from "@/tipos/api";
import { Cargando } from "@/componentes/Cargando";
import { Alerta } from "@/componentes/Alerta";
import { Instrucciones } from "./Instrucciones";
import { BloqueDePreguntas } from "./BloqueDePreguntas";
import { CuestionarioVencido } from "./CuestionarioVencido";
import { CuestionarioFinalizado } from "./CuestionarioFinalizado";

const MSG_TIEMPO_AGOTADO = "Se terminó el tiempo para completar el cuestionario.";


type Fase =
  | { tipo: "cargando" }
  | { tipo: "instrucciones"; cuestionario: CuestionarioDTO }
  | { tipo: "vencido"; cuestionario: CuestionarioDTO }
  | { tipo: "bloque"; bloque: BloqueCuestionarioDTO; vence: number; aviso?: string }
  | { tipo: "finalizado"; aviso?: string }
  | { tipo: "error"; mensaje: string };


function calcularVencimiento(bloque: BloqueCuestionarioDTO): number {
  return Date.now() + bloque.segundosRestantes * 1000;
}

export function PantallaCuestionario() {
  const [fase, setFase] = useState<Fase>({ tipo: "cargando" });
  const [enviando, setEnviando] = useState(false);

  const ingresoPedido = useRef(false);

  useEffect(() => {
    if (ingresoPedido.current) return;
    ingresoPedido.current = true;
    ingresarAlCuestionario()
      .then((cuestionario) => {
        const vencido = cuestionario.estado === "INCOMPLETO" || cuestionario.estado === "SIN_CONTESTAR";
        setFase({ tipo: vencido ? "vencido" : "instrucciones", cuestionario });
      })
      .catch((e) => setFase({ tipo: "error", mensaje: mensajeDeError(e) }));
  }, []);

  /** Aceptar en las instrucciones: comienza o retoma. */
  async function comenzar() {
    setEnviando(true);
    try {
      const bloque = await iniciarCuestionario();
      setFase(bloque ? { tipo: "bloque", bloque, vence: calcularVencimiento(bloque) } : { tipo: "finalizado" });
    } catch (e) {
      mostrarErrorDelCuestionario(e);
    } finally {
      setEnviando(false);
    }
  }

  /** El bloque se guardo y hay otro */
  function pasarAlBloque(siguiente: BloqueCuestionarioDTO, bloqueRespondido: BloqueCuestionarioDTO) {
    setFase({
      tipo: "bloque",
      bloque: siguiente,
      vence: calcularVencimiento(siguiente),
      aviso: `Ha respondido todas las preguntas del bloque ${bloqueRespondido.numeroBloque} de ${bloqueRespondido.totalBloques}.`,
    });
    window.scrollTo({ top: 0 });
  }

  async function finalizar(aviso?: string) {
    try {
      await finalizarCuestionario();
    } catch {
      // si ya estaba cerrado (por ejemplo, la API lo venció), igual se muestra el final
    }
    setFase({ tipo: "finalizado", aviso });
    window.scrollTo({ top: 0 });
  }

  function mostrarErrorDelCuestionario(e: unknown) {
    if (e instanceof ErrorDeApi && e.estado === 409) {
      setFase({ tipo: "finalizado", aviso: e.message });
    } else {
      setFase({ tipo: "error", mensaje: mensajeDeError(e) });
    }
  }

  switch (fase.tipo) {
    case "cargando":
      return <Cargando texto="Verificando su cuestionario…" />;

    case "instrucciones":
      return (
        <Instrucciones cuestionario={fase.cuestionario} enviando={enviando}
                       onAceptar={comenzar} onCancelar={() => cerrarSesion()} />
      );

    case "vencido":
      return <CuestionarioVencido cuestionario={fase.cuestionario} onSalir={() => cerrarSesion()} />;

    case "bloque":
      return (
        <BloqueDePreguntas
          key={fase.bloque.numeroBloque}
          bloque={fase.bloque}
          vence={fase.vence}
          aviso={fase.aviso}
          onSiguiente={(siguiente) => pasarAlBloque(siguiente, fase.bloque)}
          onUltimoRespondido={() => finalizar()}
          onTiempoAgotado={() => finalizar(MSG_TIEMPO_AGOTADO)}
          onCuestionarioNoDisponible={mostrarErrorDelCuestionario}
        />
      );

    case "finalizado":
      return <CuestionarioFinalizado aviso={fase.aviso} onAceptar={() => cerrarSesion()} />;

    case "error":
      return (
        <div className="panel panel-cuestionario">
          <h1 className="titulo">Cuestionario</h1>
          <Alerta mensaje={fase.mensaje} />
          <div className="acciones">
            <button type="button" className="btn btn-cancelar" onClick={() => cerrarSesion()}>Salir</button>
          </div>
        </div>
      );
  }
}
