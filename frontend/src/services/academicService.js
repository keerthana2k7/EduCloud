import { api } from './api';

export const departmentService = {
  async list(activeOnly = false) {
    const { data } = await api.get('/departments', { params: { activeOnly } });
    return data;
  },
  async get(id) {
    const { data } = await api.get(`/departments/${id}`);
    return data;
  },
  async create(payload) {
    const { data } = await api.post('/departments', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/departments/${id}`, payload);
    return data;
  },
  async deactivate(id) {
    await api.delete(`/departments/${id}`);
  },
};

export const studentService = {
  async search(params = {}) {
    const { data } = await api.get('/students', { params });
    return data;
  },
  async get(id) {
    const { data } = await api.get(`/students/${id}`);
    return data;
  },
  async getMe() {
    const { data } = await api.get('/students/me');
    return data;
  },
  async updateMe(payload) {
    const { data } = await api.patch('/students/me', payload);
    return data;
  },
  async create(payload) {
    const { data } = await api.post('/students', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/students/${id}`, payload);
    return data;
  },
  async deactivate(id) {
    await api.delete(`/students/${id}`);
  },
};

export const facultyService = {
  async search(params = {}) {
    const { data } = await api.get('/faculty', { params });
    return data;
  },
  async get(id) {
    const { data } = await api.get(`/faculty/${id}`);
    return data;
  },
  async getMe() {
    const { data } = await api.get('/faculty/me');
    return data;
  },
  async getMyCourses() {
    const { data } = await api.get('/faculty/me/courses');
    return data;
  },
  async listCourses(id) {
    const { data } = await api.get(`/faculty/${id}/courses`);
    return data;
  },
  async create(payload) {
    const { data } = await api.post('/faculty', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/faculty/${id}`, payload);
    return data;
  },
  async deactivate(id) {
    await api.delete(`/faculty/${id}`);
  },
  async assignCourse(id, payload) {
    const { data } = await api.post(`/faculty/${id}/courses`, payload);
    return data;
  },
  async unassignCourse(id, assignmentId) {
    await api.delete(`/faculty/${id}/courses/${assignmentId}`);
  },
};

export const courseService = {
  async search(params = {}) {
    const { data } = await api.get('/courses', { params });
    return data;
  },
  async get(id) {
    const { data } = await api.get(`/courses/${id}`);
    return data;
  },
  async create(payload) {
    const { data } = await api.post('/courses', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/courses/${id}`, payload);
    return data;
  },
  async deactivate(id) {
    await api.delete(`/courses/${id}`);
  },
};

export const enrollmentService = {
  async getMyEnrollments() {
    const { data } = await api.get('/enrollments/me');
    return data;
  },
  async listByStudent(studentId) {
    const { data } = await api.get(`/enrollments/student/${studentId}`);
    return data;
  },
  async listByCourse(courseId) {
    const { data } = await api.get(`/enrollments/course/${courseId}`);
    return data;
  },
  async enroll(payload) {
    const { data } = await api.post('/enrollments', payload);
    return data;
  },
  async updateStatus(id, status) {
    const { data } = await api.patch(`/enrollments/${id}/status`, { status });
    return data;
  },
  async drop(id) {
    await api.delete(`/enrollments/${id}`);
  },
};
