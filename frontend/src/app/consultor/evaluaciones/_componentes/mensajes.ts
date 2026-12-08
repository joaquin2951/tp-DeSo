/** Mensajes del CU25, con el texto de la versión de escritorio. */

export const MSG025_01 = "No ha seleccionado ningún candidato. Para continuar, seleccione al menos un candidato.";

export const MSG025_02 = "Existen uno o más candidatos seleccionados que tienen un cuestionario activo o en proceso. "
  + "Para continuar, quítelos de la grilla candidatos a evaluar.";

export const msg025_03 = (competencias: string[]) =>
  `Las siguientes competencias no pueden ser evaluadas: ${competencias.join(", ")}.`;

export const MSG025_04 = "No ha seleccionado ninguna función para evaluar. Para continuar, seleccione una.";

/** "Pérez, Juan (Nº 1001)" */
export const nombreCandidato = (c: { apellido: string | null; nombre: string | null; legajo: number }) =>
  `${c.apellido ?? ""}, ${c.nombre ?? ""} (Nº ${c.legajo})`;
