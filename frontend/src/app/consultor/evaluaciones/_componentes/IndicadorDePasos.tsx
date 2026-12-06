const PASOS = ["Candidatos", "Función", "Claves"];

/** "1 Candidatos — 2 Función — 3 Claves", con el paso actual resaltado y los anteriores tildados. */
export function IndicadorDePasos({ actual }: { actual: number }) {
  return (
    <ol className="pasos" aria-label="Pasos de la evaluación">
      {PASOS.map((nombre, i) => {
        const numero = i + 1;
        const estado = numero < actual ? "hecho" : numero === actual ? "actual" : "pendiente";
        return (
          <li key={nombre} className={`paso paso-${estado}`} aria-current={estado === "actual" ? "step" : undefined}>
            <span className="paso-numero" aria-hidden="true">{estado === "hecho" ? "✔" : numero}</span>
            <span className="paso-nombre">{nombre}</span>
            {estado === "hecho" && <span className="solo-lectores"> (completado)</span>}
          </li>
        );
      })}
    </ol>
  );
}
