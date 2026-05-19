'use client';

import React from 'react';
import { useHasRole } from '@/lib/auth/hooks';
import { UserRole } from '@/lib/types/auth';

interface RoleGuardProps {
  children: React.ReactNode;
  requiredRole: UserRole | UserRole[];
  fallback?: React.ReactNode;
}

/**
 * Component that protects routes based on user role
 * Shows fallback if user doesn't have required role
 */
export function RoleGuard({
  children,
  requiredRole,
  fallback,
}: RoleGuardProps) {
  const hasRole = useHasRole(requiredRole);

  if (!hasRole) {
    return fallback || <RoleAccessDenied />;
  }

  return <>{children}</>;
}

function RoleAccessDenied() {
  return (
    <div className="flex items-center justify-center min-h-screen">
      <div className="text-center">
        <h1 className="text-3xl font-bold mb-4">Access Denied</h1>
        <p className="text-muted-foreground mb-6">
          You do not have permission to access this resource.
        </p>
      </div>
    </div>
  );
}
