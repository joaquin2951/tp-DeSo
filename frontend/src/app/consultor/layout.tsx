import { Encabezado } from "@/componentes/Encabezado";
import { MenuLateral } from "@/componentes/MenuLateral";
import { RutaProtegida } from "@/componentes/RutaProtegida";

/** Marco de todas las pantallas del consultor: encabezado, menú lateral y el contenido. */
export default function LayoutConsultor({ children }: LayoutProps<"/consultor">) {
  return (
    <RutaProtegida rol="CONSULTOR">
      <div className="pantalla">
        <Encabezado />
        <div className="cuerpo">
          <MenuLateral />
          <main className="contenido">{children}</main>
        </div>
      </div>
    </RutaProtegida>
  );
}
