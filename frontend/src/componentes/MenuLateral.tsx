"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cerrarSesion } from "@/lib/sesion";
import { RUTAS } from "@/lib/rutas";

/** Menú del consultor. Mismas secciones que PantallaPrincipal de JavaFX. */
const SECCIONES = [
  {
    titulo: "GESTIÓN",
    enlaces: [
      { texto: "Inicio", ruta: RUTAS.inicioConsultor },
      { texto: "Puestos", ruta: RUTAS.puestos },
    ],
  },
  {
    titulo: "CONTENIDO",
    enlaces: [
      { texto: "Competencias", ruta: RUTAS.competencias },
      { texto: "Factores", ruta: RUTAS.factores },
      { texto: "Preguntas", ruta: RUTAS.preguntas },
      { texto: "Opciones de respuesta", ruta: RUTAS.opcionesDeRespuesta },
    ],
  },
  {
    titulo: "EVALUACIONES",
    enlaces: [
      { texto: "Evaluar candidatos", ruta: RUTAS.evaluarCandidatos },
      { texto: "Orden de mérito", ruta: RUTAS.ordenDeMerito },
      { texto: "Reporte comparativo", ruta: RUTAS.reporteComparativo },
      { texto: "Importar candidatos", ruta: RUTAS.importarCandidatos },
    ],
  },
];

export function MenuLateral() {
  const rutaActual = usePathname();

  // Inicio solo se marca en /consultor exacto; el resto también en sus subrutas (/consultor/puestos/nuevo)
  const estaActivo = (ruta: string) =>
    ruta === RUTAS.inicioConsultor ? rutaActual === ruta : rutaActual.startsWith(ruta);

  return (
    <nav className="menu-lateral" aria-label="Menú principal">
      {SECCIONES.map((seccion) => (
        <div key={seccion.titulo} className="menu-seccion">
          <span className="menu-seccion-titulo">{seccion.titulo}</span>
          {seccion.enlaces.map((enlace) => (
            <Link
              key={enlace.ruta}
              href={enlace.ruta}
              className={estaActivo(enlace.ruta) ? "menu-enlace menu-enlace-activo" : "menu-enlace"}
              aria-current={estaActivo(enlace.ruta) ? "page" : undefined}
            >
              {enlace.texto}
            </Link>
          ))}
        </div>
      ))}
      <button type="button" className="menu-enlace menu-salir" onClick={() => cerrarSesion()}>
        Salir
      </button>
    </nav>
  );
}
