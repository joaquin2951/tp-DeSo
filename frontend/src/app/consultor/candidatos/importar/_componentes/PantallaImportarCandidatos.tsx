"use client"

import { useRef, useState, useEffect } from "react";
import { CampoTexto } from "@/componentes/CampoTexto";
import { Alerta, TipoAlerta } from "@/componentes/Alerta";
import { importarCandidatos } from "@/servicios/candidatos";
import { mensajeDeError } from "@/lib/api";
import { ResultadoImportacion } from "@/tipos/api";

/**
 *  Pantalla de importacion de candidatos
 */

export function PantallaImportarCandidatos(){

    const inputRef = useRef<HTMLInputElement>(null);
    const [archivo, setArchivo] = useState<File | null>(null);
    const [mensajeOperacion, setMensajeOperacion] = useState<{ tipo: TipoAlerta; texto: string } | null>(null);
    const [mensajeResultado, setMensajeResultado] = useState<{tipo: TipoAlerta; texto: string} | null>(null);

    const manejarCambio = (e: React.ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        if (file) setArchivo(file);
    };

    async function importar(archivo: File){
        try{
            const resultado: ResultadoImportacion = await importarCandidatos(archivo);

            if(resultado.errores.length === 0){
                setMensajeOperacion({tipo: "exito", texto: "La importación de candidatos fue exitosa"});
            }
            else{
                setMensajeOperacion({tipo: "error", texto: "Algunas filas no pudieron ser importadas"});
            }

            const textoResultado: string = `creados: ${resultado.creados}
                                            actualizados: ${resultado.actualizados}
                                            eliminados: ${resultado.eliminados}
                                            sinCambios: ${resultado.sinCambios}
                                            errores:
                                            ${resultado.errores.length === 0 ? "sin errores" : resultado.errores.join("\n")}`
            
            setMensajeResultado({tipo: "info", texto: textoResultado});

        }
        catch(e){
            setMensajeOperacion({ tipo: "error", texto: mensajeDeError(e) });
        }
    }

    async function botonImportar(archivo?: File | null){
        if(!archivo){
            setMensajeOperacion({tipo: "info", texto: "No se seleccionó ningún archivo"});
        }
        else{
            importar(archivo);
        }
    }

    async function botonCancelar(){
        setArchivo(null);
    }

    async function botonExaminar(){
        inputRef.current?.click()
    }

    // Resetea los tres estados cuando sale de la pantalla
    useEffect(() => {
        return () => {
            setArchivo(null);
            setMensajeOperacion(null);
            setMensajeResultado(null);
        };
    }, [])


    return (
        <>
            <form className="panel panel-ancho">
                <h2 className="panel-titulo">Archivo a importar</h2>

                <div style={{display: "flex", alignItems: "flex-end", gap: "12px"}}>

                    <div style={{flex: 1, minWidth: 0}}>
                        <CampoTexto
                            etiqueta="Archivo CSV"
                            placeholder="Seleccione el archivo con el botón examinar"
                            value={archivo?.name ?? ""}
                            readOnly/>
                    </div>

                    <button 
                        type="button"
                        className="btn btn-secundario"
                        onClick={botonExaminar}>
                            📂 Examinar
                    </button>

                    <input
                        type="file"
                        ref={inputRef}
                        onChange={manejarCambio}
                        hidden
                    />
                </div>

                <h1 className="campo-etiqueta">Formato esperado:</h1>
                <p className="texto-ayuda">
                    Primera fila con los nombres de las columnas. Columnas separadas por punto y coma (;), en este orden: Nro candidato; Apellido; Nombre; Nro documento; Tipo documento (DNI, LE, LC, PP); Fecha de nacimiento (aaaa-mm-dd); Género (H/M); Nacionalidad; Email; Escolaridad; Eliminado (True/False).</p>
                <p className="texto-ayuda">
                    El Nro candidato identifica a cada candidato: si no existe se crea, si existe se actualiza y si Eliminado es True se da de baja.
                </p>

                <div style={{display: "flex", alignItems: "flex-end", gap: "12px", justifyContent: "right"}}>

                    <div style={{flex: 1, minWidth: 0, justifyContent: "center"}}>
                        {mensajeOperacion && <Alerta tipo={mensajeOperacion.tipo} mensaje={mensajeOperacion?.texto} onCerrar={() => setMensajeOperacion(null)}/>}
                    </div>

                    <button type="button" className="btn btn-primario"
                            onClick={() => botonImportar(archivo)}>
                        ⬆ Importar
                    </button>

                    <button 
                        type="button" className="btn btn-accion"
                        onClick={botonCancelar}>
                            ❌ Cancelar
                    </button>
                </div>
            </form>
            <br/>
            <div style={{ whiteSpace: "pre-line" }}>
                {mensajeResultado && <Alerta tipo={mensajeResultado.tipo} mensaje={mensajeResultado.texto} onCerrar={() => setMensajeResultado(null)}/>}
            </div>
        </>
    )
} 