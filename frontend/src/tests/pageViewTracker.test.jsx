import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor, fireEvent } from "@testing-library/react";
import { MemoryRouter, Link } from "react-router-dom";

import PageViewTracker from "../context/PageViewTracker";
import { useAuth } from "../context/AuthContext";
import { countMetric } from "../api/metricsApi";

vi.mock("../context/AuthContext", () => ({
    useAuth: vi.fn()
}));

vi.mock("../api/metricsApi", () => ({
    countMetric: vi.fn()
}));

// Componente auxiliar para poder cambiar de ruta durante los tests.
function TestWrapper({ initialRoute = "/mercado" }) {
    return (
        <MemoryRouter initialEntries={[initialRoute]}>
            <PageViewTracker />

            <Link to="/mercado">Mercado</Link>
            <Link to="/subasta">Subasta</Link>
            <Link to="/inventario">Inventario</Link>
        </MemoryRouter>
    );
}

describe("PageViewTracker", () => {

    beforeEach(() => {
        vi.clearAllMocks();
        useAuth.mockReturnValue({ token: "test-token" });
    });

    it("registra una visita cuando el usuario entra al mercado", async () => {
        render(<TestWrapper initialRoute="/mercado" />);

        await waitFor(() => {
            expect(countMetric).toHaveBeenCalledOnce();
        });

        expect(countMetric).toHaveBeenCalledWith(
            "/metrics/page-views/mercado",
            "test-token"
        );
    });

    it("registra una visita cuando el usuario entra a una subasta", async () => {
        render(<TestWrapper initialRoute="/subasta" />);

        await waitFor(() => {
            expect(countMetric).toHaveBeenCalledOnce();
        });

        expect(countMetric).toHaveBeenCalledWith(
            "/metrics/page-views/subastas",
            "test-token"
        );
    });

    it("no registra visitas en rutas que no tienen un endpoint configurado", () => {
        render(<TestWrapper initialRoute="/inventario" />);

        expect(countMetric).not.toHaveBeenCalled();
    });

    it("no registra visitas cuando el usuario no tiene token", () => {
        useAuth.mockReturnValue({ token: null });

        render(<TestWrapper initialRoute="/mercado" />);

        expect(countMetric).not.toHaveBeenCalled();
    });

    it("registra una nueva visita cuando cambia la ruta", async () => {
        render(<TestWrapper initialRoute="/mercado" />);

        await waitFor(() => {
            expect(countMetric).toHaveBeenCalledOnce();
        });

        fireEvent.click(screen.getByText("Subasta"));

        await waitFor(() => {
            expect(countMetric).toHaveBeenCalledTimes(2);
        });

        expect(countMetric).toHaveBeenNthCalledWith(
            1,
            "/metrics/page-views/mercado",
            "test-token"
        );

        expect(countMetric).toHaveBeenNthCalledWith(
            2,
            "/metrics/page-views/subastas",
            "test-token"
        );
    });

    it("no registra visitas al cambiar a una ruta sin endpoint configurado", async () => {
        render(<TestWrapper initialRoute="/mercado" />);

        await waitFor(() => {
            expect(countMetric).toHaveBeenCalledOnce();
        });

        fireEvent.click(screen.getByText("Inventario"));

        // Dejamos que React procese el cambio de ruta.
        await waitFor(() => {
            expect(screen.getByText("Inventario")).toBeInTheDocument();
        });

        expect(countMetric).toHaveBeenCalledOnce();
    });

    it("registra una visita cuando aparece el token después de cargar la página", async () => {
        useAuth.mockReturnValue({ token: null });

        const { rerender } = render(<TestWrapper initialRoute="/mercado" />);

        expect(countMetric).not.toHaveBeenCalled();

        useAuth.mockReturnValue({ token: "new-token" });

        rerender(<TestWrapper initialRoute="/mercado" />);

        await waitFor(() => {
            expect(countMetric).toHaveBeenCalledOnce();
        });

        expect(countMetric).toHaveBeenCalledWith(
            "/metrics/page-views/mercado",
            "new-token"
        );
    });
});