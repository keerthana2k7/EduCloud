import React from 'react';
import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ProtectedRoute } from '../routes/ProtectedRoute';
import { ROLES } from '../utils/format';

const mockUseAuth = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

function renderGuard(initialPath, allowedRoles) {
  return render(
    <MemoryRouter initialEntries={[initialPath]}>
      <Routes>
        <Route path="/login" element={<div>Login View</div>} />
        <Route path="/unauthorized" element={<div>Unauthorized View</div>} />
        <Route element={<ProtectedRoute allowedRoles={allowedRoles} />}>
          <Route path="/admin/dashboard" element={<div>Admin Secret View</div>} />
        </Route>
      </Routes>
    </MemoryRouter>
  );
}

describe('ProtectedRoute', () => {
  it('shows loader while session is initializing', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: false,
      initializing: true,
      hasRole: () => false,
    });
    renderGuard('/admin/dashboard', [ROLES.ADMIN]);
    expect(screen.getByText(/verifying your session/i)).toBeInTheDocument();
  });

  it('redirects unauthenticated users to /login', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: false,
      initializing: false,
      hasRole: () => false,
    });
    renderGuard('/admin/dashboard', [ROLES.ADMIN]);
    expect(screen.getByText('Login View')).toBeInTheDocument();
  });

  it('redirects authenticated users lacking required role to /unauthorized', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: true,
      initializing: false,
      hasRole: (roles) => roles.includes(ROLES.STUDENT),
    });
    renderGuard('/admin/dashboard', [ROLES.ADMIN]);
    expect(screen.getByText('Unauthorized View')).toBeInTheDocument();
  });

  it('renders protected outlet when authenticated with required role', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: true,
      initializing: false,
      hasRole: (roles) => roles.includes(ROLES.ADMIN),
    });
    renderGuard('/admin/dashboard', [ROLES.ADMIN]);
    expect(screen.getByText('Admin Secret View')).toBeInTheDocument();
  });
});
