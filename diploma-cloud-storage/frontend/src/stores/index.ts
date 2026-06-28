import { createStore } from "vuex";
import cookies from 'browser-cookies';
import { AUTH_TOKEN_KEY } from "@/api/httpClient";
import { getFiles, login, logout } from "@/api/api";
import { IFile } from "@/types";

interface IState {
    authToken: string | null;
    files: IFile[];
    notifications: any[];
    notificationsCount: number;
}

export default createStore<IState>({
    state() {
        return {
            authToken: cookies.get(AUTH_TOKEN_KEY) || null,
            files: [],
            notifications: [],
            notificationsCount: 0,
        };
    },
    mutations: {
        authToken(state: IState, val: string) {
            state.authToken = val;
        },
        files(state: IState, val: IFile[]) {
            state.files = val;
        },
        notifications(state: IState, val: any[]) {
            state.notifications = val;
        },
        notificationsCount(state: IState, val: number) {
            state.notificationsCount = val;
        }
    },
    getters: {
        isGuest(state: IState) {
            return !state.authToken;
        }
    },
    actions: {
        setAuthToken({ commit }: any, token: string) {
            commit('authToken', token);
            cookies.set(AUTH_TOKEN_KEY, token);
        },
        login({ dispatch }: any, { login: username, password }: { login: string; password: string }) {
            return login(username, password)
                .then((res: any) => {
                    dispatch('setAuthToken', res.data['auth-token']);
                    return res;
                })
                .catch((err: any) => {
                    if (err.response) {
                        throw err.response;
                    }
                    throw err;
                });
        },
        logout({ dispatch }: any) {
            return new Promise<void>((res) => {
                logout()
                    .catch(() => {})
                    .finally(() => {
                        dispatch('setAuthToken', '');
                        cookies.erase(AUTH_TOKEN_KEY);
                        res();
                    });
            });
        },
        getFiles(_: any, limit: number = 10) {
            return getFiles(limit)
                .then((res: any) => res)
                .catch((err: any) => {
                    if (err.response) {
                        throw err.response;
                    }
                    throw err;
                });
        },
        addNotification({ state, commit }: any, notification: any) {
            commit('notificationsCount', state.notificationsCount + 1);
            notification.id = state.notificationsCount;
            state.notifications.push(notification);
            return state.notifications[notification.id - 1];
        },
    }
});