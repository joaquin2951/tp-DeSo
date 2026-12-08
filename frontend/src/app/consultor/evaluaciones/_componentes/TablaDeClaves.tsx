import type { ClavesCandidatoDTO } from "@/tipos/api";

/** Candidatos con su clave de ingreso (pasos 3 y final). */
export function TablaDeClaves({ claves }: { claves: ClavesCandidatoDTO[] }) {
  return (
    <div className="tabla-contenedor">
      <table className="tabla">
        <thead>
          <tr>
            <th scope="col">Apellido</th>
            <th scope="col">Nombre</th>
            <th scope="col">Tipo Documento</th>
            <th scope="col">Nro Documento</th>
            <th scope="col">Clave de Ingreso</th>
          </tr>
        </thead>
        <tbody>
          {claves.map((c) => (
            <tr key={c.nroCandidato}>
              <td className="celda-destacada">{c.apellido}</td>
              <td>{c.nombre}</td>
              <td>{c.tipoDocumento}</td>
              <td>{c.nroDocumento}</td>
              <td><code className="clave">{c.claveAcceso}</code></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
