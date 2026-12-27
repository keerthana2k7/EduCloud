import { api } from './api';

export const announcementService = {
  async listVisible() {
    const response = await api.get('/announcements');
    return response.data;
  },
  async create(payload) {
    const response = await api.post('/announcements', payload);
    return response.data;
  },
  async deactivate(id) {
    await api.delete(`/announcements/${id}`);
  },
};
