import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AuthContext } from '../context/AuthContext';
import { makeAuth, makeUser } from '../test/fakeAuth';
import type { Role } from '../types/api';
import { RequireAuth } from './RequireAuth';
import { RequireRole } from './RequireRole';

function renderStudentPage(userRole: Role | null, loading = false) {
  const auth = makeAuth(userRole ? makeUser(userRole) : null, { loading });
  return render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={['/student']}>
        <Routes>
          <Route path="/login" element={<div>Login page</div>} />
          <Route element={<RequireAuth />}>
            <Route path="/student" element={<RequireRole role="STUDENT"><div>Student page</div></RequireRole>} />
            <Route path="/landlord" element={<div>Landlord home</div>} />
            <Route path="/admin" element={<div>Admin home</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

describe('route guards', () => {
  it('sends a logged-out visitor to the login page', () => {
    renderStudentPage(null);
    expect(screen.getByText('Login page')).toBeInTheDocument();
  });
  it('shows a spinner while the login state is being checked', () => {
    renderStudentPage(null, true);
    expect(screen.getByRole('status')).toBeInTheDocument();
    expect(screen.queryByText('Login page')).not.toBeInTheDocument();
  });
  it('lets a student open the student page', () => {
    renderStudentPage('STUDENT');
    expect(screen.getByText('Student page')).toBeInTheDocument();
  });
  it('sends a landlord away from the student page to the landlord home', () => {
    renderStudentPage('LANDLORD');
    expect(screen.getByText('Landlord home')).toBeInTheDocument();
    expect(screen.queryByText('Student page')).not.toBeInTheDocument();
  });
  it('sends an administrator to the admin home', () => {
    renderStudentPage('ADMIN');
    expect(screen.getByText('Admin home')).toBeInTheDocument();
  });
});
