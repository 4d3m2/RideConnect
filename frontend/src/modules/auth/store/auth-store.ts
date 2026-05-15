type AuthState = {
  accessToken: string | null;
  refreshToken: string | null;
};

let state: AuthState = {
  accessToken: null,
  refreshToken: null,
};

export const setAuth = (data: AuthState) => {
  state = data;
};

export const getAccessToken = () => state.accessToken;
export const getRefreshToken = () => state.refreshToken;

export const clearAuth = () => {
  state = { accessToken: null, refreshToken: null };
};
