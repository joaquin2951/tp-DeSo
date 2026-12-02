import { Encabezado } from "@/componentes/Encabezado";
import { RutaProtegida } from "@/componentes/RutaProtegida";

export default function LayoutCuestionario({ children }: LayoutProps<"/cuestionario">) {
  return (
    <RutaProtegida rol="CANDIDATO">
      <div className="pantalla">
        <Encabezado />
        <main className="contenido contenido-centrado">{children}</main>
      </div>
    </RutaProtegida>
  );
}
