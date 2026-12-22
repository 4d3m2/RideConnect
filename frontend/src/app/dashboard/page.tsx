'use client';

import { AuthGuard } from '@/components/guards/AuthGuard';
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
import { ROLE_DISPLAY_NAMES } from '@/lib/constants/auth';
import {
  LogOut,
  User,
  Mail,
  Phone,
  Calendar,
  IdCard,
  MapPin,
  Cake,
  VenusAndMars,
  BadgeCheck,
  Car,
  DollarSign,
  AlertCircle,
} from 'lucide-react';

function DashboardContent() {
  const { logout } = useAuth();
  const user = useUser();

  const handleLogout = async () => {
    try {
      await logout();
    } catch (error) {
      console.error('[Dashboard] Logout failed:', error);
    }
  };

  // Helper to get user's full name
  const fullName = user
    ? `${user.name || ''} ${user.lastname || ''}`.trim() || 'N/A'
    : 'N/A';

  // Helper to get display roles
  const roleDisplay = user?.roles?.length
    ? user.roles
        .map((role: string) => ROLE_DISPLAY_NAMES[role] || role)
        .join(', ')
    : 'No roles assigned';

  // Check if profile is complete
  const isProfileComplete = user?.profileComplete === true;

  // Check if user is driver or admin (only relevant if profile complete)
  const isDriver = isProfileComplete && user?.roles?.includes('ROLE_DRIVER');
  const isAdmin = isProfileComplete && user?.roles?.includes('ROLE_ADMIN');

  // Format date
  const formatDate = (dateString?: string | null) => {
    if (!dateString) return 'N/A';
    return new Date(dateString).toLocaleDateString('en-US', {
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
      <div className="max-w-4xl mx-auto space-y-8">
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
            onClick={handleLogout}
            className="gap-2"
          >
            <LogOut className="h-4 w-4" />
            Logout
          </Button>
        </div>

        {/* Profile Completion Warning */}
        {!isProfileComplete && (
          <Alert variant="default" className="border-amber-500 bg-amber-50">
            <AlertCircle className="h-4 w-4 text-amber-600" />
            <AlertDescription className="text-amber-800">
              Your profile is incomplete. Please complete your profile to access
              all features.
            </AlertDescription>
          </Alert>
        )}

        {/* User Profile Card */}
        <Card>
          <CardHeader className="flex flex-row items-center gap-4">
            <Avatar className="h-16 w-16">
              <AvatarImage src={user?.photo ?? undefined} alt={fullName} />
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
                  {formatDate(user?.birthDate)}
                </p>
              </div>

              {/* Account Type (Roles) - always show */}
              <div className="space-y-2">
                <p className="text-sm font-medium text-muted-foreground">
                  Account Type
                </p>
                <p className="text-lg font-semibold">{roleDisplay}</p>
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

                  {/* CIN */}
                  <div className="space-y-2">
                    <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                      <IdCard className="h-4 w-4" />
                      CIN
                    </p>
                    <p className="text-lg font-semibold">
                      {user?.cin || 'N/A'}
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

                  {/* License Number (Driver only) */}
                  {isDriver && (
                    <div className="space-y-2">
                      <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                        <Car className="h-4 w-4" />
                        License Number
                      </p>
                      <p className="text-lg font-semibold">
                        {user?.licenseNumber || 'N/A'}
                      </p>
                    </div>
                  )}

                  {/* Salary (Admin only) */}
                  {isAdmin && (
                    <div className="space-y-2">
                      <p className="text-sm font-medium text-muted-foreground flex items-center gap-1">
                        <DollarSign className="h-4 w-4" />
                        Salary
                      </p>
                      <p className="text-lg font-semibold">
                        {user?.salary
                          ? `$${user.salary.toLocaleString()}`
                          : 'N/A'}
                      </p>
                    </div>
                  )}
                </>
              )}
            </div>
          </CardContent>
        </Card>

        {/* Quick Actions */}
        <Card>
          <CardHeader>
            <CardTitle>Quick Actions</CardTitle>
            <CardDescription>Common actions you can perform</CardDescription>
          </CardHeader>
          <CardContent>
            <div className="grid md:grid-cols-2 gap-4">
              <Button variant="outline" disabled>
                Edit Profile
              </Button>
              <Button variant="outline" disabled>
                Change Password
              </Button>
              <Button variant="outline" disabled>
                Privacy Settings
              </Button>
              <Button variant="outline" disabled>
                Help & Support
              </Button>
            </div>
          </CardContent>
        </Card>

        {/* Status Cards */}
        <div className="grid md:grid-cols-3 gap-4">
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm font-medium">
                Account Status
              </CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-2xl font-bold text-green-600">Active</p>
              <p className="text-xs text-muted-foreground mt-1">
                Your account is in good standing
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm font-medium">
                Session Status
              </CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-2xl font-bold">Secure</p>
              <p className="text-xs text-muted-foreground mt-1">
                Connected via secure session
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm font-medium">Security</CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-2xl font-bold">Protected</p>
              <p className="text-xs text-muted-foreground mt-1">
                httpOnly cookie session enabled
              </p>
            </CardContent>
          </Card>
        </div>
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
