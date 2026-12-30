import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { LoginPage } from '../pages/public/LoginPage';
import { ThemeProvider } from '../context/ThemeContext';
import { ToastProvider } from '../context/ToastContext';
import { ROLES } from '../utils/format';

const mockLogin = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    login: mockLogin,
    isAuthenticated: false,
    dashboardPath: '/admin/dashboard',
  }),
}));

function renderLogin(initialEntry = '/login') {
  return render(
    <ThemeProvider>
      <ToastProvider>
        <MemoryRouter initialEntries={[initialEntry]}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/student/dashboard" element={<div>Student Dashboard</div>} />
            <Route path="/admin/dashboard" element={<div>Admin Dashboard</div>} />
          </Routes>
        </MemoryRouter>
      </ToastProvider>
    </ThemeProvider>
  );
}

describe('LoginPage', () => {
  beforeEach(() => {
    mockLogin.mockReset();
  });

  it('validates empty credentials before calling the API', async () => {
    const user = userEvent.setup();
    renderLogin();

    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(screen.getByRole('alert')).toHaveTextContent(/enter both your email/i);
    expect(mockLogin).not.toHaveBeenCalled();
  });

  it('redirects student to their own dashboard even if they originally requested an admin route', async () => {
    const user = userEvent.setup();
    mockLogin.mockResolvedValue({
      id: 10,
      fullName: 'Priya Nair',
      roles: [ROLES.STUDENT],
    });

    renderLogin({ pathname: '/login', state: { from: { pathname: '/admin/dashboard' } } });

    await user.type(screen.getByLabelText(/email address/i), 'student@educloud.dev');
    await user.type(screen.getByLabelText(/^password$/i), 'test-input-value');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByText('Student Dashboard')).toBeInTheDocument();
    });
  });

  it('displays server error message when authentication fails', async () => {
    const user = userEvent.setup();
    mockLogin.mockRejectedValue({
      response: { data: { message: 'Invalid email or password.' } },
    });

    renderLogin();

    await user.type(screen.getByLabelText(/email address/i), 'bad@educloud.dev');
    await user.type(screen.getByLabelText(/^password$/i), 'wrong-input-value');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Invalid email or password.');
    });
  });
});
