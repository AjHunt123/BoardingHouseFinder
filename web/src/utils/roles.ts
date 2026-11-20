import type { Role } from '../types/api';

/** Where each role lands after logging in. */
export function homePathFor(role: Role): string {
  switch (role) {
    case 'STUDENT':
      return '/student';
    case 'LANDLORD':
      return '/landlord';
    case 'ADMIN':
      return '/admin';
  }
}

export interface NavItem {
  to: string;
  label: string;
}

/** Menu entries per role. The server enforces the real permissions; this only decides what to show. */
export function navFor(role: Role): NavItem[] {
  const notifications = { to: '/notifications', label: 'Notifications' };
  if (role === 'STUDENT') {
    return [
      { to: '/student', label: 'Browse' },
      { to: '/student/saved', label: 'Saved' },
      { to: '/student/reservations', label: 'My reservations' },
      notifications,
    ];
  }
  return [{ to: homePathFor(role), label: 'Home' }, notifications];
}

export function roleLabel(role: Role): string {
  return role.charAt(0) + role.slice(1).toLowerCase();
}
