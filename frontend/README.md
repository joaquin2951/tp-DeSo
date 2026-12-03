# Capit@l Humano — Frontend (Next.js)

## Cómo levantarlo

1. Levantar la API (`/api`) y la base de datos, como dice el README principal.
2. En esta carpeta:
   ```bash
   cp .env.example .env.local   # en Windows: copy .env.example .env.local
   npm install
   npm run dev
   ```
3. Abrir http://localhost:3000. Demo: consultor `ADMIN` / `123`; candidato DNI `29123456`, clave `DEMO0011`.

## Organización

| Carpeta / archivo | Qué tiene |
|---|---|
| `src/app/` | Las pantallas. Cada carpeta es una ruta: `login/`, `consultor/`, `cuestionario/` |
| `src/app/consultor/layout.tsx` | Marco del consultor: encabezado + menú lateral + protección de la ruta |
| `src/componentes/` | Piezas reutilizables: `CampoTexto`, `Alerta`, `Cargando`, `ModalConfirmacion`, `RutaProtegida`, etc. |
| `src/lib/api.ts` | Cliente de la API. **Todo pedido al backend pasa por acá** (`api.get`, `api.post`, ...) |
| `src/lib/sesion.ts` | Sesión del usuario (token en localStorage) y el hook `useSesion()` |
| `src/lib/rutas.ts` | Todas las URL del frontend |
| `src/servicios/` | Una función por endpoint, agrupadas por caso de uso (ej. `autenticacion.ts`) |
| `src/tipos/api.ts` | Tipos TypeScript que copian los DTO del backend |
| `src/app/globals.css` | Estilos (mismos colores que los .css de JavaFX) |

## Cómo agregar una pantalla (ejemplo: Puestos)

1. Tipos en `src/tipos/api.ts` (`PuestoDTO`, `PuestoRequest`...).
2. Servicio en `src/servicios/puestos.ts`: `export const buscarPuestos = () => api.get<PuestoDTO[]>("/api/puestos")`.
3. Pantalla en `src/app/consultor/puestos/page.tsx`. Ya queda protegida y con el menú por el layout.
4. Errores: `catch (e) { setError(mensajeDeError(e)); if (e instanceof ErrorDeApi) setErroresCampos(e.campos) }`.

Antes de subir cambios: `npm run lint` y `npm run build`.
