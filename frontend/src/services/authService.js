import { api, ensureCsrfToken, performSilentRefresh, setAccessToken } from './api';

export const authService = {
  async login(email, password) {
    // Prime CSRF cookie before login so subsequent /refresh & /logout succeed immediately.
    const response = await api.post('/auth/login', { email, password });
    setAccessToken(response.data.accessToken);
    return response.data;
  },

  async refresh() {
    return performSilentRefresh();
  },

  async logout() {
    try {
      const csrfToken = await ensureCsrfToken();
      await api.post(
        '/auth/logout',
        {},
        {
          headers: csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {},
        }
      );
    } finally {
      setAccessToken(null);
    }
  },

  async me() {
    const response = await api.get('/auth/me');
    return response.data;
  },

  async changePassword(currentPassword, newPassword) {
    const response = await api.post('/auth/change-password', {
      currentPassword,
      newPassword,
    });
    return response.data;
  },
};
