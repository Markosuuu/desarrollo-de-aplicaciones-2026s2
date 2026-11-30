import { LIGAS } from "../constants/ligas";

function toSafeLiga(value) {
  // Devuelve el elemento de la constante, no el valor recibido
  return LIGAS.find((l) => l === value);
}

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";
// Letras (con acentos/ñ), números, espacios y algunos signos comunes en nombres
const SAFE_TERM = /^[\p{L}\p{N}\s.'’-]{1,100}$/u;
const SAFE_DATE = /^\d{4}-\d{2}-\d{2}$/;

function toSafeTerm(value) {
  if (typeof value !== "string") return undefined;
  const trimmed = value.trim();
  return SAFE_TERM.test(trimmed) ? trimmed : undefined;
}

export async function fetchPlayers({
  page = 1,
  perPage = 20,
  nombre,
  equipo,
  liga,
  token,
} = {}) {
  const params = new URLSearchParams();

  const safePage = Number.isInteger(page) && page > 0 ? page : 1;
  const safePerPage = Number.isInteger(perPage) && perPage > 0 ? perPage : 1;
  const safeNombre = toSafeTerm(nombre);
  const safeEquipo = toSafeTerm(equipo);
  const safeLiga = toSafeLiga(liga);

  params.set("page", String(safePage));
  params.set("perPage", String(safePerPage));
  if (safeNombre) params.set("nombre", safeNombre);
  if (safeEquipo) params.set("equipo", safeEquipo);
  if (safeLiga) params.set("liga", safeLiga);

  const queryString = params.toString();
  const response = await fetch(`${API_BASE_URL}/players?${queryString}`, {
    headers: {
      Accept: "application/json",
      Authorization: "Bearer " + token,
    },
  });

  const payload = await response.json().catch(() => ({}));

  if (!response.ok) {
    const message =
      payload?.error?.message ||
      payload?.message ||
      "No se pudo cargar el catálogo de jugadores.";
    throw new Error(message);
  }

  return payload;
}

export async function fetchPlayer(id, token) {
  const response = await fetch(
    `${API_BASE_URL}/players/${encodeURIComponent(id)}`,
    {
      headers: {
        Accept: "application/json",
        Authorization: "Bearer " + token,
      },
    },
  );
  const payload = await response.json().catch(() => ({}));

  return payload;
}

export async function fetchPlayerQuotesHistory(id, token) {
  const response = await fetch(
    `${API_BASE_URL}/players/${encodeURIComponent(id)}/quotes`,
    {
      headers: {
        Accept: "application/json",
        Authorization: "Bearer " + token,
      },
    },
  );
  const payload = await response.json().catch(() => ({}));

  return payload;
}

export async function getRanking({
  page = 1,
  perPage = 50,
  nombre = "",
  token,
} = {}) {
  const params = new URLSearchParams();

  params.set("page", String(page));
  params.set("perPage", String(perPage));

  const queryString = params.toString();
  const response = await fetch(
    `${API_BASE_URL}/players/ranking?${queryString}`,
    {
      method: "POST",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
        Authorization: "Bearer " + token,
      },
      body: JSON.stringify({ nombre }),
    },
  );

  const payload = await response.json().catch(() => ({}));

  if (!response.ok) {
    const message =
      payload?.error?.message ||
      payload?.message ||
      "No se pudo cargar el catálogo de jugadores.";
    throw new Error(message);
  }

  return payload;
}

export async function getQuoteByDate({ id, fecha, token } = {}) {
  if (!SAFE_DATE.test(fecha)) throw new Error("Fecha inválida.");

  const response = await fetch(
    `${API_BASE_URL}/players/${encodeURIComponent(id)}/quotes/${fecha}`,
    {
      method: "GET",
      headers: {
        Accept: "application/json",
        Authorization: "Bearer " + token,
      },
    },
  );

  const payload = await response.json().catch(() => ({}));

  if (!response.ok) {
    const message =
      payload?.error?.message ||
      payload?.message ||
      "No se pudo consultar la cotización para esa fecha.";

    throw new Error(message);
  }

  return payload;
}
