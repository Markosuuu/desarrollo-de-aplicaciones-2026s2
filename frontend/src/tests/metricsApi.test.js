import { describe, it, expect, vi, afterEach } from "vitest";
import { countMetric } from "../api/metricsApi";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

describe("countMetric", () => {

    afterEach(() => {
        vi.restoreAllMocks();
        vi.unstubAllGlobals();
    });

    it("realiza un POST al endpoint correspondiente con el token de autenticación", () => {
        const fetchMock = vi.fn().mockResolvedValue({
            ok: true
        });

        vi.stubGlobal("fetch", fetchMock);
        vi.spyOn(console, "log").mockImplementation(() => {});

        const endpoint = "/metrics/page-views/intentosDeCompra";
        const token = "test-token";

        countMetric(endpoint, token);

        expect(fetchMock).toHaveBeenCalledOnce();

        expect(fetchMock).toHaveBeenCalledWith(
            API_BASE_URL + endpoint,
            {
                method: "POST",
                headers: {
                    Authorization: `Bearer ${token}`
                }
            }
        );
    });

    it("maneja los errores de fetch sin propagarlos", async () => {
        const error = new Error("Network error");

        const fetchMock = vi.fn().mockRejectedValue(error);

        vi.stubGlobal("fetch", fetchMock);

        vi.spyOn(console, "log").mockImplementation(() => {});
        const consoleErrorSpy = vi.spyOn(console, "error").mockImplementation(() => {});

        expect(() => countMetric("/metrics/page-views/intentosDeCompra", "test-token"))
            .not.toThrow();

        // Esperamos a que se ejecute el catch de la promesa.
        await vi.waitFor(() => {
            expect(consoleErrorSpy).toHaveBeenCalledWith(
                "Error registrando visita:",
                error
            );
        });
    });
});