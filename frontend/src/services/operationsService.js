import { api } from './api';

export const attendanceService = {
  async markSingle(payload) {
    const { data } = await api.post('/attendance', payload);
    return data;
  },
  async markBulk(payload) {
    const { data } = await api.post('/attendance/bulk', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/attendance/${id}`, payload);
    return data;
  },
  async listByCourseAndDate(courseId, date) {
    const { data } = await api.get(`/attendance/course/${courseId}`, { params: { date } });
    return data;
  },
  async getMyAttendance(courseId) {
    const params = courseId ? { courseId } : {};
    const { data } = await api.get('/attendance/me', { params });
    return data;
  },
  async getMySummary(threshold) {
    const params = threshold ? { threshold } : {};
    const { data } = await api.get('/attendance/me/summary', { params });
    return data;
  },
  async listWarnings(threshold) {
    const params = threshold ? { threshold } : {};
    const { data } = await api.get('/attendance/warnings', { params });
    return data;
  },
};

export const examinationService = {
  async list(courseId) {
    const params = courseId ? { courseId } : {};
    const { data } = await api.get('/examinations', { params });
    return data;
  },
  async get(id) {
    const { data } = await api.get(`/examinations/${id}`);
    return data;
  },
  async create(payload) {
    const { data } = await api.post('/examinations', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/examinations/${id}`, payload);
    return data;
  },
  async remove(id) {
    await api.delete(`/examinations/${id}`);
  },
};

export const markService = {
  async enterSingle(payload) {
    const { data } = await api.post('/marks', payload);
    return data;
  },
  async enterBulk(payload) {
    const { data } = await api.post('/marks/bulk', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/marks/${id}`, payload);
    return data;
  },
  async listByExamination(examinationId) {
    const { data } = await api.get(`/marks/examination/${examinationId}`);
    return data;
  },
  async getMyMarks() {
    const { data } = await api.get('/marks/me');
    return data;
  },
  async getMyTranscript() {
    const { data } = await api.get('/marks/me/transcript');
    return data;
  },
  async getStudentTranscript(studentId) {
    const { data } = await api.get(`/marks/student/${studentId}/transcript`);
    return data;
  },
};

export const reportService = {
  async getAnalytics(threshold) {
    const params = threshold ? { threshold } : {};
    const { data } = await api.get('/reports/analytics', { params });
    return data;
  },
  async downloadStudentsCsv() {
    const response = await api.get('/reports/students.csv', { responseType: 'blob' });
    return response;
  },
  async downloadAttendanceWarningsCsv(threshold) {
    const params = threshold ? { threshold } : {};
    const response = await api.get('/reports/attendance-warnings.csv', {
      params,
      responseType: 'blob',
    });
    return response;
  },
  async downloadMarksCsv(examinationId) {
    const response = await api.get('/reports/marks.csv', {
      params: { examinationId },
      responseType: 'blob',
    });
    return response;
  },
};

export const auditLogService = {
  async search(params = {}) {
    const { data } = await api.get('/audit-logs', { params });
    return data;
  },
};

export const documentService = {
  async listMine() {
    const { data } = await api.get('/documents/me');
    return data;
  },
  async upload(file, documentType, studentId) {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('documentType', documentType);
    if (studentId) formData.append('studentId', String(studentId));
    const { data } = await api.post('/documents/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },
  async download(id) {
    const response = await api.get(`/documents/${id}/download`, { responseType: 'blob' });
    return response;
  },
  async remove(id) {
    await api.delete(`/documents/${id}`);
  },
};
