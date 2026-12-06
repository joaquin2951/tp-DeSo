import { formatearDecimal } from "@/lib/formato";
import type { FilaComparativaDTO } from "@/tipos/api";

/**
 * Grafico de barras horizontales
 */
export function GraficoComparativo({ filas }: { filas: FilaComparativaDTO[] }) {
  const maximo = Math.max(10, Math.ceil(Math.max(...filas.flatMap((f) => [f.puntajeRequerido, f.puntajeObtenido]), 0)));
  const ancho = (valor: number) => `${Math.max(0, (valor / maximo) * 100)}%`;
  const escala = Array.from({ length: maximo + 1 }, (_, i) => i);

  return (
    <figure className="grafico" aria-label="Gráfico de barras: puntaje requerido y obtenido por competencia">
      <div className="grafico-filas">
        {filas.map((f) => (
          <div key={f.nombreCompetencia} className="grafico-fila">
            <span className="grafico-etiqueta" title={f.nombreCompetencia}>{f.nombreCompetencia}</span>
            <div className="grafico-barras">
              <div className="grafico-barra grafico-requerido" style={{ width: ancho(f.puntajeRequerido) }}>
                <span>{formatearDecimal(f.puntajeRequerido)}</span>
              </div>
              <div className="grafico-barra grafico-obtenido" style={{ width: ancho(f.puntajeObtenido) }}>
                <span>{formatearDecimal(f.puntajeObtenido)}</span>
              </div>
            </div>
          </div>
        ))}
      </div>
      <div className="grafico-escala" aria-hidden="true">
        {escala.map((v) => (
          <span key={v} style={{ left: `${(v / maximo) * 100}%` }}>{v}</span>
        ))}
      </div>
      <figcaption className="grafico-leyenda">
        <span><i className="grafico-muestra grafico-requerido" /> Requerido</span>
        <span><i className="grafico-muestra grafico-obtenido" /> Obtenido</span>
      </figcaption>
    </figure>
  );
}
