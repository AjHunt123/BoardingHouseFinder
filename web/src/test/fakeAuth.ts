import { vi } from 'vitest';
import type { AuthState } from '../context/AuthContext';
import type { Role, UserProfile } from '../types/api';

export function makeUser(role: Role): UserProfile {
  return { uid: `uid-${role}`, email: `${role.toLowerCase()}@example.com`, fullName: `Test ${role}`, role, accountStatus: 'ACTIVE' };
}

/** A fake login state for tests, so no Firebase or server is needed. */
export function makeAuth(user: UserProfile | null, overrides: Partial<AuthState> = {}): AuthState {
  return {
    user,
    loading: false,
    error: null,
    login: vi.fn().mockResolvedValue(user),
    loginWithGoogle: vi.fn().mockResolvedValue(user),
    pendingGoogle: null,
    completeGoogle: vi.fn().mockResolvedValue(user),
    cancelGoogle: vi.fn().mockResolvedValue(undefined),
    register: vi.fn().mockResolvedValue(user),
    logout: vi.fn().mockResolvedValue(undefined),
    clearError: vi.fn(),
    refreshProfile: vi.fn().mockResolvedValue(undefined),
    ...overrides,
  };
}
