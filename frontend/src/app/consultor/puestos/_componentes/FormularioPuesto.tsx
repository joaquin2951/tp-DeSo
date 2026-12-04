"use client";

import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { ErrorDeApi, mensajeDeError } from "@/lib/api";
import { formatearPuntaje, leerPuntaje } from "@/lib/formato";
import { RUTAS } from "@/lib/rutas";
import { buscarCompetencias } from "@/servicios/competencias";
import { altaPuesto, modificarPuesto, obtenerEmpresas } from "@/servicios/puestos";
import type { CompetenciaDTO, PuestoDTO, PuestoRequest } from "@/tipos/api";

/**
 * Formulario de puesto 
*/

const MAX_TEXTO = 255;
const MSG_OBLIGATORIO = "Este campo es obligatorio.";
const MSG_LONGITUD = "El campo excede su longitud máxima.";
const MSG_CODIGO_INVALIDO = "El código debe ser un número entero positivo.";
const MSG_PUNTAJE_INVALIDO = "El puntaje mínimo debe ser un número entre 0 y 10.";
const MSG_SIN_COMPETENCIAS = "Debe agregar al menos una competencia requerida.";
const MSG_ELIJA_COMPETENCIA = "Seleccione la competencia que desea agregar.";


const MSG_API_CODIGO_DUPLICADO = "Ya existe un puesto con ese código.";
const MSG_API_NOMBRE_DUPLICADO = "Ya existe un puesto activo con ese nombre en la empresa.";

/** Una fila de la tabla de competencias */
interface CompetenciaRequerida {
  codigo: number;
  nombre: string;
  puntaje: string;
}

type Errores = Partial<Record<"codigo" | "nombre" | "empresa" | "descripcion" | "competencias", string>>;

export function FormularioPuesto({ inicial }: { inicial?: PuestoDTO }) {
  const router = useRouter();
  const esAlta = inicial === undefined;

  const [codigo, setCodigo] = useState(inicial ? String(inicial.codigo) : "");
  const [nombre, setNombre] = useState(inicial?.nombre ?? "");
  const [empresa, setEmpresa] = useState(inicial?.nombreEmpresa ?? "");
  const [descripcion, setDescripcion] = useState(inicial?.descripcion ?? "");
  const [requeridas, setRequeridas] = useState<CompetenciaRequerida[]>(
    inicial?.competencias.map((c) => ({
      codigo: c.codigoCompetencia,
      nombre: c.nombreCompetencia,
      puntaje: formatearPuntaje(c.puntajeMinimo),
    })) ?? [],
  );

  // fila para agregar una competencia
  const [competenciaElegida, setCompetenciaElegida] = useState("");
  const [puntajeNuevo, setPuntajeNuevo] = useState("");

  const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
  const [empresas, setEmpresas] = useState<string[]>([]);
  const [errores, setErrores] = useState<Errores>({});
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [guardado, setGuardado] = useState<PuestoDTO | null>(null);

  // Si el puesto ya se guardó, al ocultarse se limpia
  const recienGuardado = useRef(false);
  useLayoutEffect(() => {
    return () => {
      if (recienGuardado.current) {
        recienGuardado.current = false;
        setCodigo("");
        setNombre("");
        setEmpresa("");
        setDescripcion("");
        setRequeridas([]);
        setErrores({});
        setGuardado(null);
      }
    };
  }, []);

  useEffect(() => {
    buscarCompetencias().then(setCompetencias).catch((e) => setErrorGeneral(mensajeDeError(e)));
    obtenerEmpresas().then(setEmpresas).catch(() => setEmpresas([])); // sin sugerencias igual se puede escribir
  }, []);

  // El desplegable solo ofrece las competencias que todavía no están en la tabla
  const disponibles = competencias.filter((c) => !requeridas.some((r) => r.codigo === c.codigo));

  function agregarCompetencia() {
    const elegida = competencias.find((c) => String(c.codigo) === competenciaElegida);
    if (!elegida) {
      setErrores((prev) => ({ ...prev, competencias: MSG_ELIJA_COMPETENCIA }));
      return;
    }
    if (leerPuntaje(puntajeNuevo) === null) {
      setErrores((prev) => ({ ...prev, competencias: MSG_PUNTAJE_INVALIDO }));
      return;
    }
    setRequeridas((prev) => [...prev, { codigo: elegida.codigo, nombre: elegida.nombre, puntaje: puntajeNuevo.trim() }]);
    setCompetenciaElegida("");
    setPuntajeNuevo("");
    setErrores((prev) => ({ ...prev, competencias: undefined }));
  }

  function cambiarPuntaje(codigoCompetencia: number, puntaje: string) {
    setRequeridas((prev) => prev.map((r) => (r.codigo === codigoCompetencia ? { ...r, puntaje } : r)));
  }

  function sacarCompetencia(codigoCompetencia: number) {
    setRequeridas((prev) => prev.filter((r) => r.codigo !== codigoCompetencia));
  }

  
  function validar(): Errores {
    const e: Errores = {};
    const textoCodigo = codigo.trim();
    if (textoCodigo === "") e.codigo = MSG_OBLIGATORIO;
    else if (!/^\d{1,9}$/.test(textoCodigo) || Number(textoCodigo) <= 0) e.codigo = MSG_CODIGO_INVALIDO;

    if (nombre.trim() === "") e.nombre = MSG_OBLIGATORIO;
    else if (nombre.trim().length > MAX_TEXTO) e.nombre = MSG_LONGITUD;

    if (empresa.trim() === "") e.empresa = MSG_OBLIGATORIO;
    else if (empresa.trim().length > MAX_TEXTO) e.empresa = MSG_LONGITUD;

    if (descripcion.trim().length > MAX_TEXTO) e.descripcion = MSG_LONGITUD;

    if (requeridas.length === 0) {
      e.competencias = MSG_SIN_COMPETENCIAS;
    } else {
      const invalida = requeridas.find((r) => leerPuntaje(r.puntaje) === null);
      if (invalida) e.competencias = `${MSG_PUNTAJE_INVALIDO} (revise ${invalida.nombre})`;
    }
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
      // por ejemplo, CU10 2.C: ya hay cuestionarios y se quiso agregar o quitar competencias
      setErrorGeneral(error.message);
    }
  }

  async function aceptar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setErrorGeneral(null);
    const encontrados = validar();
    setErrores(encontrados);
    if (Object.keys(encontrados).length > 0) return;

    const datos: PuestoRequest = {
      codigo: Number(codigo),
      nombre: nombre.trim(),
      descripcion: descripcion.trim() === "" ? null : descripcion.trim(),
      empresa: empresa.trim(),
      competencias: requeridas.map((r) => ({
        codigoCompetencia: r.codigo,
        puntajeMinimo: leerPuntaje(r.puntaje) as number,
      })),
    };

    setEnviando(true);
    try {
      setGuardado(esAlta ? await altaPuesto(datos) : await modificarPuesto(Number(codigo), datos));
      recienGuardado.current = true;
    } catch (error) {
      mostrarErrorDeApi(error);
    } finally {
      setEnviando(false);
    }
  }

  function cargarOtro() {
    recienGuardado.current = false;
    setCodigo("");
    setNombre("");
    setEmpresa("");
    setDescripcion("");
    setRequeridas([]);
    setErrores({});
    setGuardado(null);
  }

  
  if (guardado) {
    return (
      <div className="panel panel-resultado" role="status">
        <h1 className="titulo">{esAlta ? "Puesto creado" : "Puesto modificado"}</h1>
        <p className="subtitulo">
          {esAlta
            ? `El puesto ${guardado.nombre} se ha creado correctamente. ¿Desea cargar otro?`
            : "La operación ha culminado con éxito."}
        </p>
        <div className="acciones acciones-izquierda">
          {esAlta && (
            <button type="button" className="btn btn-primario" onClick={cargarOtro}>Sí, cargar otro</button>
          )}
          <button type="button" className="btn btn-cancelar" onClick={() => router.push(RUTAS.puestos)}>
            {esAlta ? "No, volver al listado" : "Volver al listado"}
          </button>
        </div>
      </div>
    );
  }

  //Formulario
  return (
    <form onSubmit={aceptar} noValidate className="formulario">
      <Link href={RUTAS.puestos} className="enlace-volver">❮ Volver</Link>
      <h1 className="titulo">{esAlta ? "Alta de Puesto" : "Modificar Puesto"}</h1>
      <p className="subtitulo">
        {esAlta
          ? "Complete los datos obligatorios (*) y agregue al menos una competencia requerida."
          : "Modifique los datos del puesto. El código no puede cambiarse."}
      </p>

      {errorGeneral && <Alerta mensaje={errorGeneral} onCerrar={() => setErrorGeneral(null)} />}

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Información del Puesto</legend>
        <div className="grilla-formulario">
          <CampoTexto etiqueta="Código *" placeholder="Ingrese el código (número)" inputMode="numeric"
                      maxLength={9} value={codigo} disabled={!esAlta} autoFocus={esAlta}
                      onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ""))} error={errores.codigo} />
          <CampoTexto etiqueta="Empresa *" placeholder="Elija una empresa o escriba una nueva"
                      list="empresas-existentes" maxLength={MAX_TEXTO} value={empresa}
                      onChange={(e) => setEmpresa(e.target.value)} error={errores.empresa} />
          <datalist id="empresas-existentes">
            {empresas.map((e) => <option key={e} value={e} />)}
          </datalist>
          <CampoTexto etiqueta="Nombre del puesto *" placeholder="Ingrese el nombre del puesto"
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
        <legend className="panel-titulo">Competencias requeridas *</legend>
        <p className="texto-ayuda">
          Elija una competencia, indique el puntaje mínimo que debe alcanzar el candidato (entre 0 y 10) y
          agréguela. Los puntajes de la tabla se pueden editar.
        </p>

        <div className="fila-agregar">
          <div className="campo">
            <label htmlFor="competencia-nueva" className="campo-etiqueta">Competencia</label>
            <select id="competencia-nueva" className="campo-input" value={competenciaElegida}
                    onChange={(e) => setCompetenciaElegida(e.target.value)}>
              <option value="">Seleccione una competencia</option>
              {disponibles.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
            </select>
          </div>
          <CampoTexto etiqueta="Puntaje mínimo" placeholder="0 a 10" inputMode="decimal" maxLength={5}
                      value={puntajeNuevo} onChange={(e) => setPuntajeNuevo(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === "Enter") { e.preventDefault(); agregarCompetencia(); }
                      }} />
          <button type="button" className="btn btn-secundario" onClick={agregarCompetencia}>＋ Agregar</button>
        </div>

        {errores.competencias && <p className="campo-error" role="alert">{errores.competencias}</p>}

        <div className="tabla-contenedor">
          <table className="tabla">
            <thead>
              <tr>
                <th scope="col">Competencia</th>
                <th scope="col" className="columna-puntaje">Puntaje mínimo</th>
                <th scope="col"><span className="solo-lectores">Acciones</span></th>
              </tr>
            </thead>
            <tbody>
              {requeridas.length === 0 ? (
                <tr><td colSpan={3} className="tabla-vacia">Todavía no agregó competencias.</td></tr>
              ) : (
                requeridas.map((r) => {
                  const invalido = leerPuntaje(r.puntaje) === null;
                  return (
                    <tr key={r.codigo}>
                      <td>{r.nombre}</td>
                      <td className="columna-puntaje">
                        <input className={`campo-input campo-tabla${invalido ? " campo-input-error" : ""}`}
                               inputMode="decimal" maxLength={5} value={r.puntaje}
                               aria-label={`Puntaje mínimo de ${r.nombre}`} aria-invalid={invalido || undefined}
                               onChange={(e) => cambiarPuntaje(r.codigo, e.target.value)} />
                      </td>
                      <td className="celda-acciones">
                        <button type="button" className="btn btn-chico btn-peligro-borde"
                                aria-label={`Sacar ${r.nombre}`} onClick={() => sacarCompetencia(r.codigo)}>
                          Sacar
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </fieldset>

      <div className="acciones">
        <Link href={RUTAS.puestos} className="btn btn-cancelar">Cancelar</Link>
        <button type="submit" className="btn btn-primario" disabled={enviando}>
          {enviando ? "Guardando…" : "Aceptar"}
        </button>
      </div>
    </form>
  );
}
