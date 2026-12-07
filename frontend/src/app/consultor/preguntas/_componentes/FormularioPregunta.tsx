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
import { buscarOpcionesDeRespuesta } from "@/servicios/opcionesDeRespuesta";
import {
  altaPregunta, buscarFactoresDeCompetencia, modificarPregunta, type FactorDeCompetencia,
} from "@/servicios/preguntas";
import type { CompetenciaDTO, ModificarPreguntaRequest, OpcionDeRespuestaDTO, PreguntaDTO } from "@/tipos/api";

/** Formulario de pregunta */

const MAX_NOMBRE = 70;
const MAX_TEXTO = 500;
const MSG020_01 = "Este campo es obligatorio.";
const MSG020_02 = "El campo excede su longitud máxima.";
const MSG020_05 = "Las ponderaciones deben ser positivas o cero y su suma debe ser igual a 10.";

/** Una fila de la tabla: un ítem de la opción de respuesta y su ponderación */
interface Ponderacion {
  idItemOpcion: number;
  descripcion: string;
  valor: string;
}

type Errores = Partial<Record<"nombre" | "pregunta" | "descripcion" | "competencia" | "factor" | "opcion"
  | "ponderaciones", string>>;

const filasDe = (opcion: OpcionDeRespuestaDTO): Ponderacion[] =>
  opcion.items.map((i) => ({ idItemOpcion: i.idItemOpcion, descripcion: i.descripcion, valor: "" }));

/** Suma en centésimos, para no arrastrar errores de redondeo (3,33 + 3,33 + 3,34 = 10). */
const centesimos = (filas: Ponderacion[]) =>
  filas.reduce((suma, f) => suma + Math.round((leerPuntaje(f.valor) ?? 0) * 100), 0);

export function FormularioPregunta({ inicial }: { inicial?: PreguntaDTO }) {
  const router = useRouter();
  const esAlta = inicial === undefined;

  // la opción actual de la pregunta, con sus ponderaciones (puede estar dada de baja: igual se ofrece)
  const opcionActual: OpcionDeRespuestaDTO | null = inicial && inicial.opciones.length > 0 ? {
    idOpcionDeRespuesta: inicial.idOpcionDeRespuesta,
    nombre: inicial.nombreOpcionDeRespuesta ?? "",
    descripcion: null,
    items: inicial.opciones.map((o) => ({ idItemOpcion: o.idItemOpcion, ordenVisualizacion: o.ordenVisualizacion, descripcion: o.descripcion })),
    cantidadPreguntas: 0,
    estructuraBloqueada: true,
  } : null;
  const filasActuales = (): Ponderacion[] => inicial?.opciones.map((o) => ({
    idItemOpcion: o.idItemOpcion, descripcion: o.descripcion,
    valor: o.ponderacion === null ? "" : formatearPuntaje(o.ponderacion),
  })) ?? [];

  const [nombre, setNombre] = useState(inicial?.nombre ?? "");
  const [texto, setTexto] = useState(inicial?.pregunta ?? "");
  const [descripcion, setDescripcion] = useState(inicial?.descripcion ?? "");
  const [competencia, setCompetencia] = useState("");
  const [factor, setFactor] = useState("");
  const [opcion, setOpcion] = useState(inicial ? String(inicial.idOpcionDeRespuesta || "") : "");
  const [ponderaciones, setPonderaciones] = useState<Ponderacion[]>(filasActuales);

  const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
  const [factores, setFactores] = useState<FactorDeCompetencia[]>([]);
  const [opciones, setOpciones] = useState<OpcionDeRespuestaDTO[]>(opcionActual ? [opcionActual] : []);

  const [errores, setErrores] = useState<Errores>({});
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [guardada, setGuardada] = useState<PreguntaDTO | null>(null);

  // si ya se guardó, al ocultarse (Next 16 conserva la pantalla) se vuelve a empezar
  const recienGuardada = useRef(false);
  useLayoutEffect(() => {
    return () => {
      if (recienGuardada.current) {
        recienGuardada.current = false;
        setNombre(""); setTexto(""); setDescripcion("");
        setCompetencia(""); setFactor(""); setFactores([]);
        setOpcion(""); setPonderaciones([]);
        setErrores({}); setGuardada(null);
      }
    };
  }, []);

  useEffect(() => {
    if (esAlta) {
      buscarCompetencias().then(setCompetencias).catch((e) => setErrorGeneral(mensajeDeError(e)));
    }
    buscarOpcionesDeRespuesta()
      .then((activas) => {
        // la actual va primero aunque esté dada de baja; si está activa, se usan sus datos frescos
        setOpciones(opcionActual && !activas.some((o) => o.idOpcionDeRespuesta === opcionActual.idOpcionDeRespuesta)
          ? [opcionActual, ...activas]
          : activas);
      })
      .catch((e) => setErrorGeneral(mensajeDeError(e)));
    // eslint-disable-next-line react-hooks/exhaustive-deps -- se carga una vez por formulario
  }, []);

  async function elegirCompetencia(valor: string) {
    setCompetencia(valor);
    setFactor("");
    setFactores([]);
    setErrores((prev) => ({ ...prev, competencia: undefined, factor: undefined }));
    if (!valor) return;
    try {
      setFactores(await buscarFactoresDeCompetencia(Number(valor)));
    } catch (e) {
      setErrorGeneral(mensajeDeError(e));
    }
  }

  function elegirOpcion(valor: string) {
    setOpcion(valor);
    setErrores((prev) => ({ ...prev, opcion: undefined, ponderaciones: undefined }));
    if (inicial && Number(valor) === inicial.idOpcionDeRespuesta) {
      setPonderaciones(filasActuales()); // vuelve a la de la pregunta: se recuperan sus ponderaciones
      return;
    }
    const elegida = opciones.find((o) => String(o.idOpcionDeRespuesta) === valor);
    setPonderaciones(elegida ? filasDe(elegida) : []);
  }

  function cambiarPonderacion(idItemOpcion: number, valor: string) {
    setPonderaciones((prev) => prev.map((p) => (p.idItemOpcion === idItemOpcion ? { ...p, valor } : p)));
    setErrores((prev) => ({ ...prev, ponderaciones: undefined }));
  }

  function validar(): Errores {
    const e: Errores = {};
    if (nombre.trim() === "") e.nombre = MSG020_01;
    else if (nombre.trim().length > MAX_NOMBRE) e.nombre = MSG020_02;
    if (texto.trim() === "") e.pregunta = MSG020_01;
    else if (texto.trim().length > MAX_TEXTO) e.pregunta = MSG020_02;
    if (descripcion.trim().length > MAX_TEXTO) e.descripcion = MSG020_02;
    if (esAlta && !competencia) e.competencia = MSG020_01;
    if (esAlta && !factor) e.factor = MSG020_01;
    if (!opcion) e.opcion = MSG020_01;
    else if (ponderaciones.length < 2 || ponderaciones.some((p) => leerPuntaje(p.valor) === null)
      || centesimos(ponderaciones) !== 1000) {
      e.ponderaciones = MSG020_05;
    }
    return e;
  }

  /** Pasa los errores de la API a los campos del formulario */
  function mostrarErrorDeApi(error: unknown) {
    if (!(error instanceof ErrorDeApi)) {
      setErrorGeneral(mensajeDeError(error));
      return;
    }
    const campos = Object.entries(error.campos);
    if (campos.length > 0) {
      // 400 de @Valid: "ponderaciones[0].ponderacion" va a la tabla
      const porCampo: Errores = {};
      const clave: Record<string, keyof Errores> = {
        nombre: "nombre", pregunta: "pregunta", descripcion: "descripcion", codigoFactor: "factor",
        idOpcionDeRespuesta: "opcion", ponderaciones: "ponderaciones",
      };
      for (const [campo, mensaje] of campos) {
        const destino = clave[campo.split(/[.[]/)[0]];
        if (destino) porCampo[destino] = mensaje;
        else setErrorGeneral(mensaje);
      }
      setErrores(porCampo);
    } else if (error.message === MSG020_05) {
      setErrores({ ponderaciones: error.message });
    } else {
      // MSG020_03 (pregunta repetida en el factor), factor u opción dados de baja, 404…
      setErrorGeneral(error.message);
    }
  }

  async function aceptar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setErrorGeneral(null);
    const encontrados = validar();
    setErrores(encontrados);
    if (Object.keys(encontrados).length > 0) return;

    const datos: ModificarPreguntaRequest = {
      nombre: nombre.trim(),
      pregunta: texto.trim(),
      descripcion: descripcion.trim() === "" ? null : descripcion.trim(),
      idOpcionDeRespuesta: Number(opcion),
      ponderaciones: ponderaciones.map((p) => ({ idItemOpcion: p.idItemOpcion, ponderacion: leerPuntaje(p.valor) as number })),
    };

    setEnviando(true);
    try {
      setGuardada(esAlta
        ? await altaPregunta({ ...datos, codigoFactor: Number(factor) })
        : await modificarPregunta(inicial.idPregunta, datos));
      recienGuardada.current = true;
    } catch (error) {
      mostrarErrorDeApi(error);
    } finally {
      setEnviando(false);
    }
  }

  /** Para cargar varias preguntas del mismo factor: quedan la competencia, el factor y la opción. */
  function cargarOtra() {
    recienGuardada.current = false;
    setNombre(""); setTexto(""); setDescripcion("");
    setPonderaciones((prev) => prev.map((p) => ({ ...p, valor: "" })));
    setErrores({}); setGuardada(null);
  }

  if (guardada) {
    return (
      <div className="panel panel-resultado" role="status">
        <h1 className="titulo">{esAlta ? "Pregunta creada" : "Pregunta modificada"}</h1>
        <p className="subtitulo">
          {esAlta
            ? `La pregunta ${guardada.nombre} se ha creado correctamente. ¿Desea cargar otra?`
            : "La operación ha culminado con éxito."}
        </p>
        <div className="acciones acciones-izquierda">
          {esAlta && (
            <button type="button" className="btn btn-primario" onClick={cargarOtra}>Sí, cargar otra</button>
          )}
          <button type="button" className="btn btn-cancelar" onClick={() => router.push(RUTAS.preguntas)}>
            {esAlta ? "No, volver al listado" : "Volver al listado"}
          </button>
        </div>
      </div>
    );
  }

  const suma = centesimos(ponderaciones) / 100;
  const sumaCorrecta = ponderaciones.length > 0 && centesimos(ponderaciones) === 1000
    && ponderaciones.every((p) => leerPuntaje(p.valor) !== null);

  return (
    <form onSubmit={aceptar} noValidate className="formulario">
      <Link href={RUTAS.preguntas} className="enlace-volver">❮ Volver</Link>
      <h1 className="titulo">{esAlta ? "Alta de Preguntas" : "Modificar Pregunta"}</h1>
      <p className="subtitulo">
        {esAlta
          ? "Complete los datos obligatorios (*) para registrar una nueva pregunta en el sistema."
          : "Modifique los datos que desee cambiar. La competencia y el factor no pueden cambiarse."}
      </p>

      {errorGeneral && <Alerta mensaje={errorGeneral} onCerrar={() => setErrorGeneral(null)} />}

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Información de la Pregunta</legend>
        <div className="grilla-formulario">
          <CampoTexto etiqueta="Nombre de pregunta *" placeholder="Ingrese el nombre de la pregunta"
                      maxLength={MAX_NOMBRE} value={nombre} autoFocus
                      onChange={(e) => setNombre(e.target.value)} error={errores.nombre} />
          {esAlta ? (
            <div className="campo">
              <label htmlFor="competencia" className="campo-etiqueta">Competencia *</label>
              <select id="competencia" className={`campo-input${errores.competencia ? " campo-input-error" : ""}`}
                      value={competencia} onChange={(e) => elegirCompetencia(e.target.value)}
                      aria-invalid={errores.competencia ? true : undefined}>
                <option value="">Seleccione una competencia</option>
                {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
              </select>
              {errores.competencia && <span className="campo-error">{errores.competencia}</span>}
            </div>
          ) : (
            <CampoTexto etiqueta="Competencia *" value={inicial.nombreCompetencia} disabled readOnly />
          )}
          <div className="campo campo-completo">
            <label htmlFor="texto" className="campo-etiqueta">Pregunta *</label>
            <textarea id="texto" className={`campo-input${errores.pregunta ? " campo-input-error" : ""}`}
                      placeholder="Ingrese el texto de la pregunta." maxLength={MAX_TEXTO} rows={2}
                      value={texto} onChange={(e) => setTexto(e.target.value)}
                      aria-invalid={errores.pregunta ? true : undefined} />
            {errores.pregunta && <span className="campo-error">{errores.pregunta}</span>}
          </div>
          {esAlta ? (
            <div className="campo">
              <label htmlFor="factor" className="campo-etiqueta">Factor *</label>
              <select id="factor" className={`campo-input${errores.factor ? " campo-input-error" : ""}`}
                      value={factor} disabled={!competencia}
                      onChange={(e) => { setFactor(e.target.value); setErrores((p) => ({ ...p, factor: undefined })); }}
                      aria-invalid={errores.factor ? true : undefined}>
                <option value="">{competencia ? "Seleccione el factor" : "Elija antes la competencia"}</option>
                {factores.map((f) => <option key={f.codigo} value={f.codigo}>{f.nombre}</option>)}
              </select>
              {errores.factor && <span className="campo-error">{errores.factor}</span>}
            </div>
          ) : (
            <CampoTexto etiqueta="Factor *" value={inicial.nombreFactor} disabled readOnly />
          )}
          <div className="campo">
            <label htmlFor="opcion" className="campo-etiqueta">Opción de respuesta *</label>
            <select id="opcion" className={`campo-input${errores.opcion ? " campo-input-error" : ""}`}
                    value={opcion} onChange={(e) => elegirOpcion(e.target.value)}
                    aria-invalid={errores.opcion ? true : undefined}>
              <option value="">Seleccione una respuesta predefinida</option>
              {opciones.map((o) => <option key={o.idOpcionDeRespuesta} value={o.idOpcionDeRespuesta}>{o.nombre}</option>)}
            </select>
            {errores.opcion && <span className="campo-error">{errores.opcion}</span>}
          </div>
          <div className="campo campo-completo">
            <label htmlFor="descripcion" className="campo-etiqueta">Descripción</label>
            <textarea id="descripcion" className={`campo-input${errores.descripcion ? " campo-input-error" : ""}`}
                      placeholder="Ingrese la descripción (opcional)." maxLength={MAX_TEXTO} rows={2}
                      value={descripcion} onChange={(e) => setDescripcion(e.target.value)}
                      aria-invalid={errores.descripcion ? true : undefined} />
            {errores.descripcion && <span className="campo-error">{errores.descripcion}</span>}
          </div>
        </div>
      </fieldset>

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Opciones de respuesta y ponderaciones *</legend>
        <p className="texto-ayuda">Deben ser positivas o cero y sumar 10. Se aceptan hasta dos decimales.</p>

        {errores.ponderaciones && <p className="campo-error" role="alert">{errores.ponderaciones}</p>}

        <div className="tabla-contenedor">
          <table className="tabla">
            <thead>
              <tr>
                <th scope="col" className="columna-orden">Orden</th>
                <th scope="col">Descripción de opción</th>
                <th scope="col" className="columna-puntaje">Ponderación</th>
              </tr>
            </thead>
            <tbody>
              {ponderaciones.length === 0 ? (
                <tr><td colSpan={3} className="tabla-vacia">Seleccione una opción de respuesta.</td></tr>
              ) : (
                ponderaciones.map((p, indice) => {
                  const invalida = p.valor.trim() !== "" && leerPuntaje(p.valor) === null;
                  return (
                    <tr key={p.idItemOpcion}>
                      <td className="columna-orden celda-numero">{indice + 1}</td>
                      <td>{p.descripcion}</td>
                      <td className="columna-puntaje">
                        <input className={`campo-input campo-tabla${invalida ? " campo-input-error" : ""}`}
                               inputMode="decimal" maxLength={5} placeholder="0 a 10" value={p.valor}
                               aria-label={`Ponderación de ${p.descripcion}`} aria-invalid={invalida || undefined}
                               onChange={(e) => cambiarPonderacion(p.idItemOpcion, e.target.value)} />
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
            {ponderaciones.length > 0 && (
              <tfoot>
                <tr className="fila-suma">
                  <td colSpan={2}>Suma</td>
                  <td className="columna-puntaje">
                    <span className={sumaCorrecta ? "texto-ok" : "texto-no"} aria-live="polite">
                      {formatearPuntaje(suma)} / 10 {sumaCorrecta ? "✔" : ""}
                    </span>
                  </td>
                </tr>
              </tfoot>
            )}
          </table>
        </div>
      </fieldset>

      <div className="acciones">
        <Link href={RUTAS.preguntas} className="btn btn-cancelar">Cancelar</Link>
        <button type="submit" className="btn btn-primario" disabled={enviando}>
          {enviando ? "Guardando…" : "✔ Aceptar"}
        </button>
      </div>
    </form>
  );
}
