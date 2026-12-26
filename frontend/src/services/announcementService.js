import { api } from './api';

export const announcementService = {
  async listVisible() {
    const response = await api.get('/announcements');
    return response.data;
  },
};
