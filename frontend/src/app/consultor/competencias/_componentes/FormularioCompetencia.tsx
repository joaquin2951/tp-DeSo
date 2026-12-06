"use client";

import { useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { ErrorDeApi, mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { altaCompetencia, modificarCompetencia } from "@/servicios/competencias";
import type { CompetenciaDTO, CompetenciaRequest, TipoCompetencia } from "@/tipos/api";

/**
 * Formulario de competencia (alta y modificación)
 */

const MAX_TEXTO = 255;
const MSG_OBLIGATORIO = "Este campo es obligatorio.";
const MSG_LONGITUD = "El campo excede su longitud máxima.";
const MSG_CODIGO_INVALIDO = "El código debe ser un número entero positivo.";

// Mensajes de GestorDeCompetencias
const MSG_API_CODIGO_DUPLICADO = "Ya existe una competencia con ese código.";
const MSG_API_NOMBRE_DUPLICADO = "Ya existe una competencia activa con ese nombre.";

/** Cómo se muestra cada tipo en pantalla */
export const NOMBRE_TIPO: Record<TipoCompetencia, string> = {
  TECNICA: "Técnica",
  ACTITUDINAL: "Actitudinal",
};

type Errores = Partial<Record<"codigo" | "nombre" | "descripcion" | "tipo", string>>;

export function FormularioCompetencia({ inicial }: { inicial?: CompetenciaDTO }) {
  const router = useRouter();
  const esAlta = inicial === undefined;

  const [codigo, setCodigo] = useState(inicial ? String(inicial.codigo) : "");
  const [nombre, setNombre] = useState(inicial?.nombre ?? "");
  const [tipo, setTipo] = useState<TipoCompetencia | "">(inicial?.tipo ?? "");
  const [descripcion, setDescripcion] = useState(inicial?.descripcion ?? "");

  const [errores, setErrores] = useState<Errores>({});
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [guardado, setGuardado] = useState<CompetenciaDTO | null>(null);

  // Si la competencia ya se guardó, al ocultarse se limpia
  const recienGuardado = useRef(false);
  useLayoutEffect(() => {
    return () => {
      if (recienGuardado.current) {
        recienGuardado.current = false;
        limpiar();
      }
    };
  }, []);

  function limpiar() {
    setCodigo("");
    setNombre("");
    setTipo("");
    setDescripcion("");
    setErrores({});
    setGuardado(null);
  }

  function validar(): Errores {
    const e: Errores = {};
    const textoCodigo = codigo.trim();
    if (textoCodigo === "") e.codigo = MSG_OBLIGATORIO;
    else if (!/^\d{1,9}$/.test(textoCodigo) || Number(textoCodigo) <= 0) e.codigo = MSG_CODIGO_INVALIDO;

    if (nombre.trim() === "") e.nombre = MSG_OBLIGATORIO;
    else if (nombre.trim().length > MAX_TEXTO) e.nombre = MSG_LONGITUD;

    if (tipo === "") e.tipo = MSG_OBLIGATORIO;

    if (descripcion.trim().length > MAX_TEXTO) e.descripcion = MSG_LONGITUD;
    return e;
  }

  /** Pasa los errores de la API a los campos del formulario */
  function mostrarErrorDeApi(error: unknown) {
    if (!(error instanceof ErrorDeApi)) {
      setErrorGeneral(mensajeDeError(error));
      return;
    }
    if (error.message === MSG_API_CODIGO_DUPLICADO) {
      setErrores({ codigo: error.message });
    } else if (error.message === MSG_API_NOMBRE_DUPLICADO) {
      setErrores({ nombre: error.message });
    } else if (Object.keys(error.campos).length > 0) {
      // 400 de @Valid: cada mensaje va a su campo
      const porCampo: Errores = {};
      for (const [campo, mensaje] of Object.entries(error.campos)) {
        porCampo[campo as keyof Errores] = mensaje;
      }
      setErrores(porCampo);
    } else {
      setErrorGeneral(error.message);
    }
  }

  async function aceptar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setErrorGeneral(null);
    const encontrados = validar();
    setErrores(encontrados);
    if (Object.keys(encontrados).length > 0 || tipo === "") return;

    const datos: CompetenciaRequest = {
      codigo: Number(codigo),
      nombre: nombre.trim(),
      descripcion: descripcion.trim() === "" ? null : descripcion.trim(),
      tipo,
    };

    setEnviando(true);
    try {
      setGuardado(esAlta ? await altaCompetencia(datos) : await modificarCompetencia(Number(codigo), datos));
      recienGuardado.current = true;
    } catch (error) {
      mostrarErrorDeApi(error);
    } finally {
      setEnviando(false);
    }
  }

  function cargarOtro() {
    recienGuardado.current = false;
    limpiar();
  }

  if (guardado) {
    return (
      <div className="panel panel-resultado" role="status">
        <h1 className="titulo">{esAlta ? "Competencia creada" : "Competencia modificada"}</h1>
        <p className="subtitulo">
          {esAlta
            ? `La competencia ${guardado.nombre} se ha creado correctamente. ¿Desea cargar otra?`
            : "La operación ha culminado con éxito."}
        </p>
        <div className="acciones acciones-izquierda">
          {esAlta && (
            <button type="button" className="btn btn-primario" onClick={cargarOtro}>Sí, cargar otra</button>
          )}
          <button type="button" className="btn btn-cancelar" onClick={() => router.push(RUTAS.competencias)}>
            {esAlta ? "No, volver al listado" : "Volver al listado"}
          </button>
        </div>
      </div>
    );
  }

  // Formulario
  return (
    <form onSubmit={aceptar} noValidate className="formulario">
      <Link href={RUTAS.competencias} className="enlace-volver">❮ Volver</Link>
      <h1 className="titulo">{esAlta ? "Alta de Competencia" : "Modificar Competencia"}</h1>
      <p className="subtitulo">
        {esAlta
          ? "Complete los datos obligatorios (*)."
          : "Modifique los datos de la competencia. El código no puede cambiarse."}
      </p>

      {errorGeneral && <Alerta mensaje={errorGeneral} onCerrar={() => setErrorGeneral(null)} />}

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Información de la Competencia</legend>
        <div className="grilla-formulario">
          <CampoTexto etiqueta="Código *" placeholder="Ingrese el código (número)" inputMode="numeric"
                      maxLength={9} value={codigo} disabled={!esAlta} autoFocus={esAlta}
                      onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ""))} error={errores.codigo} />
          <div className="campo">
            <label htmlFor="tipo" className="campo-etiqueta">Tipo *</label>
            <select id="tipo" className={`campo-input${errores.tipo ? " campo-input-error" : ""}`}
                    value={tipo} onChange={(e) => setTipo(e.target.value as TipoCompetencia | "")}
                    aria-invalid={errores.tipo ? true : undefined}>
              <option value="">Seleccione el tipo</option>
              {Object.entries(NOMBRE_TIPO).map(([valor, texto]) => (
                <option key={valor} value={valor}>{texto}</option>
              ))}
            </select>
            {errores.tipo && <span className="campo-error">{errores.tipo}</span>}
          </div>
          <CampoTexto etiqueta="Nombre de la competencia *" placeholder="Ingrese el nombre de la competencia"
                      maxLength={MAX_TEXTO} value={nombre} autoFocus={!esAlta}
                      onChange={(e) => setNombre(e.target.value)} error={errores.nombre} />
          <div className="campo campo-completo">
            <label htmlFor="descripcion" className="campo-etiqueta">Descripción</label>
            <textarea id="descripcion" className={`campo-input${errores.descripcion ? " campo-input-error" : ""}`}
                      placeholder="Ingrese la descripción (opcional)." maxLength={MAX_TEXTO} rows={3}
                      value={descripcion} onChange={(e) => setDescripcion(e.target.value)}
                      aria-invalid={errores.descripcion ? true : undefined} />
            {errores.descripcion && <span className="campo-error">{errores.descripcion}</span>}
          </div>
        </div>
      </fieldset>

      <div className="acciones">
        <Link href={RUTAS.competencias} className="btn btn-cancelar">Cancelar</Link>
        <button type="submit" className="btn btn-primario" disabled={enviando}>
          {enviando ? "Guardando…" : "Aceptar"}
        </button>
      </div>
    </form>
  );
}
