'use client';

import { AuthGuard } from '@/components/guards/AuthGuard';
import { CompleteProfile } from '@/components/auth/CompleteProfile';
import { safeAvatar } from '@/lib/auth/avatar';
import { useAuth, useUser } from '@/lib/auth/hooks';
import { Button } from '@/components/ui/button';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import { Alert, AlertDescription } from '@/components/ui/alert';
import {
  LogOut,
  User,
  Mail,
  Phone,
  Calendar,
  MapPin,
  Cake,
  VenusAndMars,
  BadgeCheck,
} from 'lucide-react';

function DashboardContent() {
  const { logout, error } = useAuth();
  const user = useUser();

  // Helper to get user's full name
  const fullName = user
    ? `${user.name || ''} ${user.lastname || ''}`.trim() || 'N/A'
    : 'N/A';

  // Check if profile is complete
  const isProfileComplete = user?.profileComplete === true;

  // Format date
  const formatDate = (dateString?: string | null) => {
    if (!dateString) return 'N/A';
    return new Date(
      dateString.length === 10 ? dateString + 'T00:00:00' : dateString,
    ).toLocaleDateString('en-US', {
      year: 'numeric',
      month: 'long',
      day: 'numeric',
    });
  };

  // Get avatar initials (always show)
  const getInitials = () => {
    const first = user?.name?.[0] || '';
    const last = user?.lastname?.[0] || '';
    return (first + last).toUpperCase() || 'U';
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-background to-muted p-4 md:p-8">
      <div className="max-w-4xl mx-auto space-y-8 [overflow-wrap:anywhere]">
        {/* Header */}
        <div className="flex items-center justify-between flex-wrap gap-4">
          <div>
            <h1 className="text-3xl font-bold">Dashboard</h1>
            <p className="text-muted-foreground mt-2">
              Welcome back, {user?.name || 'User'}!
            </p>
          </div>
          <Button
            variant="outline"
            size="lg"
            onClick={logout}
            className="gap-2"
          >
            <LogOut className="h-4 w-4" />
            Logout
          </Button>
        </div>

        {error && (
          <Alert variant="destructive">
            <AlertDescription>{error}</AlertDescription>
          </Alert>
        )}
        {!isProfileComplete && <CompleteProfile />}
        {/* User Profile Card */}
        <Card>
          <CardHeader className="flex flex-row items-center gap-4">
            <Avatar className="h-16 w-16">
              <AvatarImage
                src={safeAvatar(user?.photo)}
                referrerPolicy="no-referrer"
                alt={fullName}
              />
              <AvatarFallback>{getInitials()}</AvatarFallback>
            </Avatar>
            <div>
              <CardTitle className="flex items-center gap-2">
                <User className="h-5 w-5" />
                Profile Information
              </CardTitle>
              <CardDescription>
                {isProfileComplete
                  ? 'Your account details and personal information'
                  : 'Basic account information (profile incomplete)'}
              </CardDescription>
            </div>
          </CardHeader>
          <CardContent className="space-y-6">
            <div className="grid md:grid-cols-2 gap-6">
              <div className="space-y-2">
                <p className="text-sm font-medium text-muted-foreground">
                  Account status
                </p>
                <p className="text-lg font-semibold">{user?.status ?? 'N/A'}</p>
              </div>

              {/* Full Name - always show */}
              <div className="space-y-2">
                <p className="text-sm font-medium text-muted-foreground">
                  Full Name
                </p>
                <p className="text-lg font-semibold">{fullName}</p>
              </div>

              {/* Email - always show */}
              <div className="space-y-2">
                <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                  <Mail className="h-4 w-4" />
                  Email
                </p>
                <p className="text-lg font-semibold break-all">
                  {user?.email || 'N/A'}
                </p>
              </div>

              {/* Birth Date - always show */}
              <div className="space-y-2">
                <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                  <Cake className="h-4 w-4" />
                  Birth Date
                </p>
                <p className="text-lg font-semibold">
                  {isProfileComplete ? formatDate(user?.birthDate) : 'N/A'}
                </p>
              </div>

              {/* Member Since - always show */}
              <div className="space-y-2">
                <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                  <Calendar className="h-4 w-4" />
                  Member Since
                </p>
                <p className="text-lg font-semibold">
                  {formatDate(user?.createdAt)}
                </p>
              </div>

              {/* Email Verified - always show */}
              <div className="space-y-2">
                <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                  <BadgeCheck className="h-4 w-4" />
                  Email Verified
                </p>
                <p className="text-lg font-semibold">
                  {user?.verified ? (
                    <span className="text-green-600">Verified</span>
                  ) : (
                    <span className="text-amber-600">Pending</span>
                  )}
                </p>
              </div>

              {/* ===== FIELDS BELOW ONLY SHOW IF PROFILE IS COMPLETE ===== */}
              {isProfileComplete && (
                <>
                  {/* Phone */}
                  <div className="space-y-2">
                    <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                      <Phone className="h-4 w-4" />
                      Phone Number
                    </p>
                    <p className="text-lg font-semibold">
                      {user?.phone || 'N/A'}
                    </p>
                  </div>

                  {/* Sex */}
                  <div className="space-y-2">
                    <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                      <VenusAndMars className="h-4 w-4" />
                      Sex
                    </p>
                    <p className="text-lg font-semibold">
                      {user?.sex
                        ? user.sex.charAt(0) + user.sex.slice(1).toLowerCase()
                        : 'N/A'}
                    </p>
                  </div>

                  {/* Address */}
                  <div className="space-y-2">
                    <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                      <MapPin className="h-4 w-4" />
                      Address
                    </p>
                    <p className="text-lg font-semibold">
                      {user?.address || 'N/A'}
                    </p>
                  </div>
                </>
              )}
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}

export default function DashboardPage() {
  return (
    <AuthGuard>
      <DashboardContent />
    </AuthGuard>
  );
}
