"use client";

import { useLayoutEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { ErrorDeApi, mensajeDeError } from "@/lib/api";
import { RUTAS } from "@/lib/rutas";
import { altaOpcionDeRespuesta, modificarOpcionDeRespuesta } from "@/servicios/opcionesDeRespuesta";
import type { OpcionDeRespuestaDTO, OpcionDeRespuestaRequest } from "@/tipos/api";

/** Formulario de opción de respuesta */

const MAX_NOMBRE = 70;
const MAX_DESCRIPCION = 255;
const MAX_ITEM = 100;
const MINIMO_ITEMS = 2;
const MSG_OBLIGATORIO = "Este campo es obligatorio.";
const MSG_LONGITUD = "El campo excede su longitud máxima.";

const MSG_API_NOMBRE_DUPLICADO = "Ya existe una opción de respuesta con ese nombre.";

/** Una fila de la grilla */
interface Item {
  clave: number;
  idItemOpcion: number | null;
  descripcion: string;
}

type Errores = Partial<Record<"nombre" | "descripcion" | "items", string>>;

const normalizar = (texto: string) => texto.trim().toUpperCase();

export function FormularioOpcion({ inicial }: { inicial?: OpcionDeRespuestaDTO }) {
  const router = useRouter();
  const esAlta = inicial === undefined;
  // en la modificación no se agregan ni quitan ítems; si la usan preguntas, tampoco se reordenan
  const bloqueada = inicial?.estructuraBloqueada ?? false;

  const [nombre, setNombre] = useState(inicial?.nombre ?? "");
  const [descripcion, setDescripcion] = useState(inicial?.descripcion ?? "");
  const [items, setItems] = useState<Item[]>(
    inicial?.items.map((i, n) => ({ clave: n, idItemOpcion: i.idItemOpcion, descripcion: i.descripcion })) ?? [],
  );
  const proximaClave = useRef(inicial?.items.length ?? 0);
  const [itemNuevo, setItemNuevo] = useState("");

  const [errores, setErrores] = useState<Errores>({});
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [guardada, setGuardada] = useState<OpcionDeRespuestaDTO | null>(null);

  // si ya se guardó, al ocultarse (Next 16 conserva la pantalla) se vuelve a empezar
  const recienGuardada = useRef(false);
  useLayoutEffect(() => {
    return () => {
      if (recienGuardada.current) {
        recienGuardada.current = false;
        setNombre("");
        setDescripcion("");
        setItems([]);
        setItemNuevo("");
        setErrores({});
        setGuardada(null);
      }
    };
  }, []);

  function errorDeItems(mensaje: string | undefined) {
    setErrores((prev) => ({ ...prev, items: mensaje }));
  }

  function agregarItem() {
    const texto = itemNuevo.trim();
    if (texto === "") return errorDeItems("Ingrese la descripción del ítem que desea agregar.");
    if (texto.length > MAX_ITEM) return errorDeItems(`La descripción del ítem excede su longitud máxima (${MAX_ITEM}).`);
    if (items.some((i) => normalizar(i.descripcion) === normalizar(texto))) {
      return errorDeItems(`Ya existe un ítem con la descripción ${texto}.`);
    }
    setItems((prev) => [...prev, { clave: proximaClave.current++, idItemOpcion: null, descripcion: texto }]);
    setItemNuevo("");
    errorDeItems(undefined);
  }

  function cambiarDescripcion(clave: number, texto: string) {
    setItems((prev) => prev.map((i) => (i.clave === clave ? { ...i, descripcion: texto } : i)));
  }

  function mover(indice: number, desplazamiento: -1 | 1) {
    setItems((prev) => {
      const destino = indice + desplazamiento;
      if (destino < 0 || destino >= prev.length) return prev;
      const copia = [...prev];
      [copia[indice], copia[destino]] = [copia[destino], copia[indice]];
      return copia;
    });
  }

  function quitar(clave: number) {
    setItems((prev) => prev.filter((i) => i.clave !== clave));
  }

  function validar(): Errores {
    const e: Errores = {};
    if (nombre.trim() === "") e.nombre = MSG_OBLIGATORIO;
    else if (nombre.trim().length > MAX_NOMBRE) e.nombre = MSG_LONGITUD;

    if (descripcion.trim().length > MAX_DESCRIPCION) e.descripcion = MSG_LONGITUD;

    if (items.length < MINIMO_ITEMS) {
      e.items = `Debe cargar al menos ${MINIMO_ITEMS} ítems de respuesta.`;
    } else if (items.some((i) => i.descripcion.trim() === "" || i.descripcion.trim().length > MAX_ITEM)) {
      e.items = `Todos los ítems deben tener descripción (máximo ${MAX_ITEM} caracteres).`;
    } else {
      const vistas = new Set<string>();
      const repetido = items.find((i) => {
        const clave = normalizar(i.descripcion);
        if (vistas.has(clave)) return true;
        vistas.add(clave);
        return false;
      });
      if (repetido) {
        e.items = `La descripción del ítem ${repetido.descripcion.trim()} está repetida: `
          + "cada ítem debe tener una descripción distinta.";
      }
    }
    return e;
  }

  /** Pasa los errores de la API a los campos del formulario */
  function mostrarErrorDeApi(error: unknown) {
    if (!(error instanceof ErrorDeApi)) {
      setErrorGeneral(mensajeDeError(error));
      return;
    }
    if (error.message === MSG_API_NOMBRE_DUPLICADO) {
      setErrores({ nombre: error.message });
    } else if (Object.keys(error.campos).length > 0) {
      // 400 de @Valid: "items[1].descripcion" se muestra en la grilla
      const porCampo: Errores = {};
      for (const [campo, mensaje] of Object.entries(error.campos)) {
        const clave = campo.split(/[.[]/)[0] as keyof Errores;
        porCampo[clave] = mensaje;
      }
      setErrores(porCampo);
    } else if (error.estado === 400 || error.estado === 409) {
      setErrores({ items: error.message }); // reglas de los ítems (repetidos, reordenar en uso…)
    } else {
      setErrorGeneral(error.message); // por ejemplo, 404 si otro usuario la dio de baja
    }
  }

  async function aceptar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setErrorGeneral(null);
    const encontrados = validar();
    setErrores(encontrados);
    if (Object.keys(encontrados).length > 0) return;

    const datos: OpcionDeRespuestaRequest = {
      nombre: nombre.trim(),
      descripcion: descripcion.trim() === "" ? null : descripcion.trim(),
      items: items.map((i) => ({ idItemOpcion: i.idItemOpcion, descripcion: i.descripcion.trim() })),
    };

    setEnviando(true);
    try {
      setGuardada(esAlta
        ? await altaOpcionDeRespuesta(datos)
        : await modificarOpcionDeRespuesta(inicial.idOpcionDeRespuesta, datos));
      recienGuardada.current = true;
    } catch (error) {
      mostrarErrorDeApi(error);
    } finally {
      setEnviando(false);
    }
  }

  function cargarOtra() {
    recienGuardada.current = false;
    setNombre("");
    setDescripcion("");
    setItems([]);
    setItemNuevo("");
    setErrores({});
    setGuardada(null);
  }

  if (guardada) {
    return (
      <div className="panel panel-resultado" role="status">
        <h1 className="titulo">{esAlta ? "Opción de respuesta creada" : "Opción de respuesta modificada"}</h1>
        <p className="subtitulo">
          {esAlta
            ? `La opción de respuesta ${guardada.nombre} se ha creado correctamente. ¿Desea cargar otra?`
            : "La operación ha culminado con éxito."}
        </p>
        <div className="acciones acciones-izquierda">
          {esAlta && (
            <button type="button" className="btn btn-primario" onClick={cargarOtra}>Sí, cargar otra</button>
          )}
          <button type="button" className="btn btn-cancelar" onClick={() => router.push(RUTAS.opcionesDeRespuesta)}>
            {esAlta ? "No, volver al listado" : "Volver al listado"}
          </button>
        </div>
      </div>
    );
  }

  return (
    <form onSubmit={aceptar} noValidate className="formulario">
      <Link href={RUTAS.opcionesDeRespuesta} className="enlace-volver">❮ Volver</Link>
      <h1 className="titulo">{esAlta ? "Alta de Opciones de Respuesta" : "Modificar Opción de Respuesta"}</h1>
      <p className="subtitulo">
        {esAlta
          ? "Complete los datos obligatorios (*) y cargue al menos dos ítems de respuesta."
          : "Modifique los datos de la opción de respuesta. El nombre no puede cambiarse."}
      </p>

      {errorGeneral && <Alerta mensaje={errorGeneral} onCerrar={() => setErrorGeneral(null)} />}

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Información de la Opción de Respuesta</legend>
        <div className="grilla-formulario">
          <CampoTexto etiqueta="Nombre *" placeholder="Ingrese el nombre (ej: Frecuencia 1 a 5)"
                      maxLength={MAX_NOMBRE} value={nombre} disabled={!esAlta} autoFocus={esAlta}
                      onChange={(e) => setNombre(e.target.value)} error={errores.nombre} />
          <div className="campo campo-completo">
            <label htmlFor="descripcion" className="campo-etiqueta">Descripción</label>
            <textarea id="descripcion" className={`campo-input${errores.descripcion ? " campo-input-error" : ""}`}
                      placeholder="Ingrese la descripción (opcional)." maxLength={MAX_DESCRIPCION} rows={2}
                      value={descripcion} onChange={(e) => setDescripcion(e.target.value)}
                      aria-invalid={errores.descripcion ? true : undefined} />
            {errores.descripcion && <span className="campo-error">{errores.descripcion}</span>}
          </div>
        </div>
      </fieldset>

      <fieldset className="panel panel-ancho">
        <legend className="panel-titulo">Ítems de respuesta *</legend>
        {esAlta ? (
          <p className="texto-ayuda">
            Los ítems se muestran en el orden de la grilla. Las descripciones se pueden editar en la tabla.
          </p>
        ) : (
          <div className="alerta alerta-info" role="note">
            {bloqueada
              ? "Esta opción de respuesta está siendo usada por preguntas: solo puede modificar la descripción "
                + "de sus ítems. No se pueden agregar, quitar ni reordenar."
              : "En la modificación no se pueden agregar ni quitar ítems: puede cambiar su descripción y su orden."}
          </div>
        )}

        {esAlta && (
          <div className="fila-agregar fila-agregar-item">
            <CampoTexto etiqueta="Nuevo ítem" placeholder="Descripción del nuevo ítem" maxLength={MAX_ITEM}
                        value={itemNuevo} onChange={(e) => setItemNuevo(e.target.value)}
                        onKeyDown={(e) => {
                          if (e.key === "Enter") { e.preventDefault(); agregarItem(); }
                        }} />
            <button type="button" className="btn btn-secundario" onClick={agregarItem}>➕ Agregar ítem</button>
          </div>
        )}

        {errores.items && <p className="campo-error" role="alert">{errores.items}</p>}

        <div className="tabla-contenedor">
          <table className="tabla">
            <thead>
              <tr>
                <th scope="col" className="columna-orden">Orden</th>
                <th scope="col">Descripción del ítem</th>
                <th scope="col"><span className="solo-lectores">Acciones</span></th>
              </tr>
            </thead>
            <tbody>
              {items.length === 0 ? (
                <tr><td colSpan={3} className="tabla-vacia">Todavía no cargó ítems.</td></tr>
              ) : (
                items.map((item, indice) => (
                  <tr key={item.clave}>
                    <td className="columna-orden celda-numero">{indice + 1}</td>
                    <td>
                      <input className="campo-input campo-tabla campo-item" maxLength={MAX_ITEM}
                             value={item.descripcion} aria-label={`Descripción del ítem ${indice + 1}`}
                             onChange={(e) => cambiarDescripcion(item.clave, e.target.value)} />
                    </td>
                    <td className="celda-acciones">
                      {!bloqueada && (
                        <>
                          <button type="button" className="btn btn-chico btn-cancelar" disabled={indice === 0}
                                  aria-label={`Subir el ítem ${indice + 1}`} onClick={() => mover(indice, -1)}>
                            ▲ Subir
                          </button>
                          <button type="button" className="btn btn-chico btn-cancelar"
                                  disabled={indice === items.length - 1}
                                  aria-label={`Bajar el ítem ${indice + 1}`} onClick={() => mover(indice, 1)}>
                            ▼ Bajar
                          </button>
                        </>
                      )}
                      {esAlta && (
                        <button type="button" className="btn btn-chico btn-peligro-borde"
                                aria-label={`Quitar el ítem ${indice + 1}`} onClick={() => quitar(item.clave)}>
                          🗑 Quitar
                        </button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </fieldset>

      <div className="acciones">
        <Link href={RUTAS.opcionesDeRespuesta} className="btn btn-cancelar">Cancelar</Link>
        <button type="submit" className="btn btn-primario" disabled={enviando}>
          {enviando ? "Guardando…" : "✔ Aceptar"}
        </button>
      </div>
    </form>
  );
}
