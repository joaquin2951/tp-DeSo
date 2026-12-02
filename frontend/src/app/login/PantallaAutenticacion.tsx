"use client";

import { useEffect, useState, type FormEvent } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { Alerta } from "@/componentes/Alerta";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Cargando } from "@/componentes/Cargando";
import { ErrorDeApi, mensajeDeError } from "@/lib/api";
import { rutaDeInicio } from "@/lib/rutas";
import { useSesion } from "@/lib/sesion";
import { iniciarSesionCandidato, iniciarSesionConsultor } from "@/servicios/autenticacion";
import { TIPOS_DOCUMENTO, type Rol, type TipoDocumento } from "@/tipos/api";

const MSG_CAMPOS_VACIOS = "Se deben completar todos los campos";


export function PantallaAutenticacion() {
  const router = useRouter();
  const sesion = useSesion();
  const motivo = useSearchParams().get("motivo");

  const [modo, setModo] = useState<Rol>("CONSULTOR");

  // Consultor
  const [usuario, setUsuario] = useState("");
  const [contrasenia, setContrasenia] = useState("");
  // Candidato
  const [tipoDocumento, setTipoDocumento] = useState<TipoDocumento>("DNI");
  const [nroDocumento, setNroDocumento] = useState("");
  const [clave, setClave] = useState("");

  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [erroresCampos, setErroresCampos] = useState<Record<string, string>>({});
  const [avisoSesionExpirada, setAvisoSesionExpirada] = useState(motivo === "expirada");

  // Si ya hay una sesión abierta, no tiene sentido mostrar el login
  useEffect(() => {
    if (sesion) router.replace(rutaDeInicio(sesion.rol));
  }, [sesion, router]);

  function limpiarMensajes() {
    setError(null);
    setErroresCampos({});
    setAvisoSesionExpirada(false);
  }

  function limpiarCampos() {
    setUsuario("");
    setContrasenia("");
    setNroDocumento("");
    setClave("");
    limpiarMensajes();
  }

  function cambiarModo(nuevo: Rol) {
    setModo(nuevo);
    limpiarCampos();
  }

  async function ingresar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    limpiarMensajes();

    const completos = modo === "CONSULTOR"
      ? usuario.trim() !== "" && contrasenia !== ""
      : nroDocumento.trim() !== "" && clave !== "";
    if (!completos) {
      setError(MSG_CAMPOS_VACIOS);
      return;
    }

    setEnviando(true);
    try {
      const nueva = modo === "CONSULTOR"
        ? await iniciarSesionConsultor({ usuario: usuario.trim(), contrasenia })
        : await iniciarSesionCandidato({ tipoDocumento, nroDocumento: nroDocumento.trim(), clave });
      router.replace(rutaDeInicio(nueva.rol));
    } catch (err) {
      setError(mensajeDeError(err));
      if (err instanceof ErrorDeApi) setErroresCampos(err.campos);
     
      setContrasenia("");
      setClave("");
      setEnviando(false);
    }
  }

  // Mientras se lee la sesión, o si ya hay una y se está redirigiendo
  if (sesion !== null) return <Cargando pantallaCompleta />;

  return (
    <div className="login-contenedor">
      <form className="login-tarjeta" onSubmit={ingresar} noValidate>
        <div>
          <h1 className="login-titulo">Iniciar Sesión</h1>
          <p className="login-subtitulo">Seleccione su modo de acceso al sistema</p>
        </div>

        <div className="selector-modo" role="group" aria-label="Modo de acceso">
          <button type="button" aria-pressed={modo === "CONSULTOR"}
                  className={modo === "CONSULTOR" ? "selector-modo-btn selector-modo-activo" : "selector-modo-btn"}
                  onClick={() => cambiarModo("CONSULTOR")}>
            Consultor / Admin
          </button>
          <button type="button" aria-pressed={modo === "CANDIDATO"}
                  className={modo === "CANDIDATO" ? "selector-modo-btn selector-modo-activo" : "selector-modo-btn"}
                  onClick={() => cambiarModo("CANDIDATO")}>
            Candidato
          </button>
        </div>

        <hr className="separador" />

        {avisoSesionExpirada && (
          <Alerta tipo="info" mensaje="Su sesión expiró. Vuelva a ingresar." onCerrar={() => setAvisoSesionExpirada(false)} />
        )}
        {error && <Alerta mensaje={error} onCerrar={() => setError(null)} />}

        {modo === "CONSULTOR" ? (
          <div className="login-campos">
            <CampoTexto
              etiqueta="Nombre de Usuario"
              placeholder="Ej: JPEREZLINDO"
              autoComplete="username"
              autoFocus
              maxLength={15}
              value={usuario}
              onChange={(e) => setUsuario(e.target.value.toUpperCase())}
              error={erroresCampos.usuario}
            />
            <CampoTexto
              etiqueta="Contraseña"
              type="password"
              placeholder="••••••••"
              autoComplete="current-password"
              maxLength={20}
              value={contrasenia}
              onChange={(e) => setContrasenia(e.target.value)}
              error={erroresCampos.contrasenia}
            />
          </div>
        ) : (
          <div className="login-campos">
            <div className="fila-documento">
              <div className="campo">
                <label htmlFor="tipo-documento" className="campo-etiqueta">Tipo Doc.</label>
                <select id="tipo-documento" className="campo-input" value={tipoDocumento}
                        onChange={(e) => setTipoDocumento(e.target.value as TipoDocumento)}>
                  {TIPOS_DOCUMENTO.map((tipo) => <option key={tipo} value={tipo}>{tipo}</option>)}
                </select>
              </div>
              <CampoTexto
                etiqueta="Nro. Documento"
                placeholder="Ej: 29123456"
                inputMode="numeric"
                autoFocus
                maxLength={15}
                value={nroDocumento}
                onChange={(e) => setNroDocumento(e.target.value)}
                error={erroresCampos.nroDocumento}
              />
            </div>
            <CampoTexto
              etiqueta="Clave de Acceso"
              type="password"
              placeholder="Clave provista en la invitación"
              autoComplete="off"
              maxLength={20}
              value={clave}
              onChange={(e) => setClave(e.target.value)}
              error={erroresCampos.clave}
            />
          </div>
        )}

        <div className="login-acciones">
          <button type="submit" className="btn btn-primario btn-ancho" disabled={enviando}>
            {enviando ? "Ingresando…" : "Ingresar"}
          </button>
          <button type="button" className="btn btn-cancelar btn-ancho" onClick={limpiarCampos} disabled={enviando}>
            Cancelar
          </button>
        </div>
      </form>
    </div>
  );
}
