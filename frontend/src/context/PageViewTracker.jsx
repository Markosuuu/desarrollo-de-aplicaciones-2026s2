import { useEffect } from "react";
import { useLocation } from "react-router-dom";
import { useAuth } from "./AuthContext";
import { countMetric } from "../api/metricsApi";

const PAGE_VIEW_ENDPOINTS = {
    "/mercado": "/metrics/page-views/mercado",
    "/subasta": "/metrics/page-views/subastas",
};

export default function PageViewTracker() {

    const location = useLocation();
    const { token } = useAuth();

    useEffect(() => {
        const endpoint = PAGE_VIEW_ENDPOINTS[location.pathname];

        if (!endpoint || !token) {
            console.log("Se va")
            return
        };

        void countMetric(endpoint, token)

    }, [location.pathname, token]);

    return null;
}