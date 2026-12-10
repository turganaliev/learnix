import axios from 'axios';

const api = axios.create({
    baseURL: process.env.REACT_APP_API_URL || 'http://localhost:8080/api',
    // The free hosting tier shuts the server down when it is idle and takes
    // most of a minute to start it again. Anything shorter than this gives up
    // while the server is still on its way back.
    timeout: 60000
});

api.interceptors.request.use((config) => {
    const token = localStorage.getItem('token');
    if (token) {
        config.headers.Authorization = 'Bearer ' + token;
    }
    return config;
});

export default api;
