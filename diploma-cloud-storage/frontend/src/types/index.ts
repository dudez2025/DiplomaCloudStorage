export interface IFile {
    filename: string;
    size: number;
    editedAt: number;
    selected?: boolean;
    error?: boolean;
    ext?: string;
}

export interface ILoginRequest {
    login: string;
    password: string;
}

export interface ILoginResponse {
    'auth-token': string;
}

export interface IErrorResponse {
    message: string;
    id: number;
}

export interface IFileInfoResponse {
    filename: string;
    size: number;
    editedAt: number;
}