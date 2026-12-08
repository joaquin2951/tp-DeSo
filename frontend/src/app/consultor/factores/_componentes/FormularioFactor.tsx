"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { ErrorDeApi, mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { buscarCompetencias } from "@/servicios/competencias";
import { altaFactor, modificarFactor, obtenerOrdenesPosibles } from "@/servicios/factores";
import type { CompetenciaDTO, FactorDTO, FactorRequest } from "@/tipos/api";

/**
 * Formulario de factor. 
*/

const MAX_TEXTO = 255;
const MSG_OBLIGATORIO = "Este campo es obligatorio.";
const MSG_LONGITUD = "El campo excede su longitud máxima.";
const MSG_CODIGO_INVALIDO = "El código debe ser un número entero positivo.";


const MSG_API_CODIGO_DUPLICADO = "Ya existe un factor con ese código.";
const MSG_API_NOMBRE_DUPLICADO = "Ya existe un factor activo con ese nombre en la competencia.";


type Errores = Partial<Record<"codigo" | "nombre" | "descripcion" | "codigoCompetencia" | "nroOrden", string>>;

export function FormularioFactor({ inicial }: { inicial?: FactorDTO }) {
  const router = useRouter();
  const esAlta = inicial === undefined;

  const [codigo, setCodigo] = useState(inicial ? String(inicial.codigo) : "");
  const [nombre, setNombre] = useState(inicial?.nombre ?? "");
  const [descripcion, setDescripcion] = useState(inicial?.descripcion ?? "");
  const [codigoCompetencia, setCodigoCompetencia] = useState(inicial ? String(inicial.codigoCompetencia) : "");
  const [nroOrden, setNroOrden] = useState(inicial ? String(inicial.nroOrden) : "",
  );

  const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
  const [ordenes, setOrdenes] = useState<number[]>([]);
  const [errores, setErrores] = useState<Errores>({});
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [guardado, setGuardado] = useState<FactorDTO | null>(null);


  useEffect(() => {
    buscarCompetencias().then(setCompetencias).catch((e) => setErrorGeneral(mensajeDeError(e)));
  }, []);

  useEffect(() => {
    if (!codigoCompetencia) {
      setOrdenes([]);
      setNroOrden("");
      return;
    }

    obtenerOrdenesPosibles(Number(codigoCompetencia), esAlta ? "true" : "false")
      .then(setOrdenes)
      .catch((e) => setErrorGeneral(mensajeDeError(e)));
  }, [codigoCompetencia, esAlta]);
 
  function validar(): Errores {
    const e: Errores = {};
    const textoCodigo = codigo.trim();
    if (textoCodigo === "") e.codigo = MSG_OBLIGATORIO;
    else if (!/^\d{1,9}$/.test(textoCodigo) || Number(textoCodigo) <= 0) e.codigo = MSG_CODIGO_INVALIDO;

    if (nombre.trim() === "") e.nombre = MSG_OBLIGATORIO;
    else if (nombre.trim().length > MAX_TEXTO) e.nombre = MSG_LONGITUD;

    if (descripcion.trim().length > MAX_TEXTO) e.descripcion = MSG_LONGITUD;

    if (!codigoCompetencia) e.codigoCompetencia = MSG_OBLIGATORIO;
    
    if (!nroOrden || !ordenes.includes(Number(nroOrden))) e.nroOrden = MSG_OBLIGATORIO;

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
      // 400 de @Valid: "competencias[0].puntajeMinimo" se muestra en la tabla de competencias
      const porCampo: Errores = {};
      for (const [campo, mensaje] of Object.entries(error.campos)) {
        const clave = campo.split(/[.[]/)[0] as keyof Errores;
        porCampo[clave] = mensaje;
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
    if (Object.keys(encontrados).length > 0) return;

    const datos: FactorRequest = {
      codigo: Number(codigo),
      nombre: nombre.trim(),
      descripcion: descripcion.trim() === "" ? null : descripcion.trim(),
      codigoCompetencia: Number(codigoCompetencia),
      nroOrden: Number(nroOrden),
    };

    setEnviando(true);
    try {
      setGuardado(esAlta ? await altaFactor(datos) : await modificarFactor(Number(codigo), datos));
    } catch (error) {
      mostrarErrorDeApi(error);
    } finally {
      setEnviando(false);
    }
  }

  function cargarOtro() {
    setCodigo("");
    setNombre("");
    setDescripcion("");
    setCodigoCompetencia("");
    setNroOrden("");
    setOrdenes([]);
    setErrores({});
    setGuardado(null);
  }

  
  if (guardado) {
    return (
      <div className="panel panel-resultado" role="status">
        <h1 className="titulo">{esAlta ? "Factor creado" : "Factor modificado"}</h1>
        <p className="subtitulo">
          {esAlta
            ? `El factor ${guardado.nombre} se ha creado correctamente. ¿Desea cargar otro?`
            : "La operación ha culminado con éxito."}
        </p>
        <div className="acciones acciones-izquierda">
          {esAlta && (
            <button type="button" className="btn btn-primario" onClick={cargarOtro}>Sí, cargar otro</button>
          )}
          <button type="button" className="btn btn-cancelar" onClick={() => router.push(RUTAS.factores)}>
            {esAlta ? "No, volver al listado" : "Volver al listado"}
          </button>
        </div>
      </div>
    );
  }

  //Formulario
  return (
    <form onSubmit={aceptar} noValidate className="formulario">
      <Link href={RUTAS.factores} className="enlace-volver">❮ Volver</Link>
      <h1 className="titulo">{esAlta ? "Alta de Factor" : "Modificar Factor"}</h1>
      <p className="subtitulo">
        {esAlta
          ? "Complete los datos obligatorios (*)"
          : "Modifique los datos del factor."}
      </p>

      {errorGeneral && <Alerta mensaje={errorGeneral} onCerrar={() => setErrorGeneral(null)} />}

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Información del Factor</legend>
        <div className="grilla-formulario">
          <CampoTexto etiqueta="Código *" placeholder="Ingrese el código (número)" inputMode="numeric"
                      maxLength={9} value={codigo} disabled={!esAlta} autoFocus={esAlta}
                      onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ""))} error={errores.codigo} />
          <div className="campo">
            <label htmlFor="competencia" className="campo-etiqueta">Competencia *</label>
            <select id="competencia" className="campo-input" value={codigoCompetencia} disabled={!esAlta}
              onChange={(e) => {
                setCodigoCompetencia(e.target.value);
                setNroOrden("");
              }}>
            
              <option value="">Seleccione una competencia</option>
              {competencias.map((c) => (<option key={c.codigo} value={c.codigo}>{c.nombre}</option>
              ))}
            </select>
            {errores.codigoCompetencia && (<span className="campo-error">{errores.codigoCompetencia}</span>)}
          </div>
          <CampoTexto etiqueta="Nombre del factor *" placeholder="Ingrese el nombre del factor"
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

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Orden del factor *</legend>

        <div className="campo">
          <label htmlFor="orden" className="campo-etiqueta">Número de orden *</label>
            <select id="orden" className="campo-input" value={nroOrden} disabled={!codigoCompetencia || enviando}
                    onChange={(e) => setNroOrden(e.target.value)}>
              <option value="">Seleccione el orden</option>
              {ordenes.map((orden) => (<option key={orden} value={orden}>{orden}</option>))}
            </select>
            {errores.nroOrden && (<span className="campo-error">{errores.nroOrden}</span>)}
          </div>
      </fieldset>

      <div className="acciones">
        <Link href={RUTAS.factores} className="btn btn-cancelar">Cancelar</Link>
        <button type="submit" className="btn btn-primario" disabled={enviando}>
          {enviando ? "Guardando…" : "Aceptar"}
        </button>
      </div>
    </form>
  );
}
