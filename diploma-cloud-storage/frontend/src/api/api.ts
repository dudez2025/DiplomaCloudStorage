import httpClient from "@/api/httpClient";

export const login = (login: string, password: string) => {
    return httpClient.post('/login', { login, password });
};

export const logout = () => {
    return httpClient.post('/logout');
};

export const getFiles = (limit: number) => {
    return httpClient.get(`/list?limit=${limit}`);
};

export const uploadFile = (file: any, filename: string) => {
    const formData = new FormData();
    formData.append('file', file);
    return httpClient.post(`/file?filename=${filename}`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    });
};

export const downloadFile = (filename: string) => {
    return httpClient.get(`/file?filename=${filename}`, {
        responseType: 'blob'
    });
};

export const updateFile = (filename: string, fileData: any) => {
    return httpClient.put(`/file?filename=${filename}`, fileData);
};

export const deleteFile = (filename: string) => {
    return httpClient.delete(`/file?filename=${filename}`);
};