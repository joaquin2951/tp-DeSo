import { Suspense } from "react";
import type { Metadata } from "next";
import { Encabezado } from "@/componentes/Encabezado";
import { Cargando } from "@/componentes/Cargando";
import { PantallaAutenticacion } from "./PantallaAutenticacion";

export const metadata: Metadata = { title: "Iniciar sesión | Capit@l Humano" };

export default function PaginaLogin() {
  return (
    <div className="pantalla">
      <Encabezado />
      {/* useSearchParams (para leer ?motivo=expirada) necesita estar dentro de un Suspense */}
      <Suspense fallback={<Cargando pantallaCompleta />}>
        <PantallaAutenticacion />
      </Suspense>
    </div>
  );
}
