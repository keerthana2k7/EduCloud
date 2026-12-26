import { api } from './api';

export const dashboardService = {
  async getAdminDashboard() {
    const response = await api.get('/dashboard/admin');
    return response.data;
  },

  async getFacultyDashboard() {
    const response = await api.get('/dashboard/faculty');
    return response.data;
  },

  async getStudentDashboard() {
    const response = await api.get('/dashboard/student');
    return response.data;
  },
};
