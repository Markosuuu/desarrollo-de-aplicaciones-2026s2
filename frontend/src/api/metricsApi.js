const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

export async function countMetric(endpoint, token) {
    console.log(API_BASE_URL + endpoint)
    fetch(API_BASE_URL + endpoint, {
            method: "POST",
            headers: {
                Authorization: `Bearer ${token}`
            }
    }).catch(error => {
        console.error("Error registrando visita:", error);
    });
}