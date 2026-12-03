import Link from "next/link";
import type { Metadata } from "next";
import { RUTAS } from "@/lib/rutas";
import { Bienvenida } from "./Bienvenida";

export const metadata: Metadata = { title: "Inicio | Capit@l Humano" };


const ACCESOS = [
  { icono: "📝", titulo: "Evaluar candidatos", descripcion: "Asignar cuestionarios", ruta: RUTAS.evaluarCandidatos },
  { icono: "🏆", titulo: "Orden de mérito", descripcion: "Emitir el ranking de un puesto", ruta: RUTAS.ordenDeMerito },
  { icono: "📊", titulo: "Reporte comparativo", descripcion: "Comparar candidatos", ruta: RUTAS.reporteComparativo },
  { icono: "📥", titulo: "Importar candidatos", descripcion: "Desde el archivo del sistema de CV", ruta: RUTAS.importarCandidatos },
];

export default function PaginaInicioConsultor() {
  return (
    <>
      <Bienvenida />
      <p className="subtitulo">Seleccione una opción para comenzar a trabajar.</p>

      <h2 className="titulo-seccion">EVALUACIONES Y REPORTES</h2>
      <div className="grilla-tarjetas">
        {ACCESOS.map((acceso) => (
          <Link key={acceso.ruta} href={acceso.ruta} className="tarjeta-acceso">
            <span className="tarjeta-icono" aria-hidden="true">{acceso.icono}</span>
            <span>
              <span className="tarjeta-titulo">{acceso.titulo}</span>
              <span className="tarjeta-descripcion">{acceso.descripcion}</span>
            </span>
          </Link>
        ))}
      </div>
    </>
  );
}
