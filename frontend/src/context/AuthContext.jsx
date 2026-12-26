import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authService } from '../services/authService';
import { registerAuthFailureHandler, setAccessToken } from '../services/api';
import { getDashboardPathForRoles, getPrimaryRole } from '../utils/format';

const AuthContext = createContext(null);

// Non-secret hint flag indicating an active cookie-based session exists.
// Prevents unnecessary 401 refresh calls for anonymous visitors on the landing page.
const SESSION_HINT_KEY = 'ec_has_session';

function setSessionHint(active) {
  try {
    if (active) {
      sessionStorage.setItem(SESSION_HINT_KEY, '1');
    } else {
      sessionStorage.removeItem(SESSION_HINT_KEY);
    }
  } catch {
    // Ignore storage errors
  }
}

function hasSessionHint() {
  try {
    return sessionStorage.getItem(SESSION_HINT_KEY) === '1';
  } catch {
    return false;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [initializing, setInitializing] = useState(true);

  const clearSession = useCallback(() => {
    setAccessToken(null);
    setUser(null);
    setSessionHint(false);
  }, []);

  useEffect(() => {
    registerAuthFailureHandler(clearSession);
    return () => registerAuthFailureHandler(null);
  }, [clearSession]);

  useEffect(() => {
    let active = true;

    async function bootstrapSession() {
      if (!hasSessionHint()) {
        if (active) setInitializing(false);
        return;
      }
      try {
        const data = await authService.refresh();
        if (active) {
          setUser(data.user);
          setSessionHint(true);
        }
      } catch {
        if (active) {
          clearSession();
        }
      } finally {
        if (active) setInitializing(false);
      }
    }

    bootstrapSession();
    return () => {
      active = false;
    };
  }, [clearSession]);

  const login = useCallback(async (email, password) => {
    const data = await authService.login(email, password);
    setUser(data.user);
    setSessionHint(true);
    return data.user;
  }, []);

  const logout = useCallback(async () => {
    try {
      await authService.logout();
    } catch {
      // Clear local session even if server cookie was already revoked/expired
    } finally {
      clearSession();
    }
  }, [clearSession]);

  const refreshProfile = useCallback(async () => {
    const profile = await authService.me();
    setUser(profile);
    return profile;
  }, []);

  const roles = useMemo(() => user?.roles || [], [user]);
  const primaryRole = useMemo(() => getPrimaryRole(roles), [roles]);
  const dashboardPath = useMemo(() => getDashboardPathForRoles(roles), [roles]);

  const hasRole = useCallback(
    (allowedRoles = []) => {
      if (!allowedRoles.length) return true;
      return roles.some((role) => allowedRoles.includes(role));
    },
    [roles]
  );

  const value = useMemo(
    () => ({
      user,
      roles,
      primaryRole,
      dashboardPath,
      isAuthenticated: Boolean(user),
      initializing,
      hasRole,
      login,
      logout,
      clearSession,
      refreshProfile,
    }),
    [user, roles, primaryRole, dashboardPath, initializing, hasRole, login, logout, clearSession, refreshProfile]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
