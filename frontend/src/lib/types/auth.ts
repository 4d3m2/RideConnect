import { USER_ROLES } from '@/lib/constants/auth';

// ─────────────────────────────────────────────────────────────────
// DOMAIN TYPES — match backend field names exactly
// ─────────────────────────────────────────────────────────────────

export type UserRole   = typeof USER_ROLES[keyof typeof USER_ROLES];
export type UserStatus = 'ACTIVE' | 'PENDING' | 'SUSPENDED' | 'DELETED';
export type AuthProvider = 'LOCAL' | 'GOOGLE' | 'GITHUB';

/**
 * Matches backend UserResponseDto field names exactly.
 * No mapping required — what the backend sends is what we use.
 */
export interface User {
  id:              string;
  name:            string;       
  lastname:        string;      
  birthDate:       string | null;
  age:             number;
  sex:             string | null;
  address:         string | null;
  cin:             string;
  email:           string;
  phone:           string;
  photo:           string | null;
  verified:        boolean;    
  profileComplete: boolean;
  status:          UserStatus;
  roles:           UserRole[];
  rating:          number | null;
  licenseNumber:   string | null;
  salary:          number | null;
  createdAt:       string;
  updatedAt:       string;
}

// ─────────────────────────────────────────────────────────────────
// API RESPONSE TYPES
// ─────────────────────────────────────────────────────────────────

/**
 * Matches backend MessageResponseDto: { message: string }
 * Returned by: register, logout, verifyEmail, password flows
 */
export interface MessageResponse {
  message: string;
}

/**
 * Matches backend ErrorResponse exactly.
 * Every API error from our backend has this shape.
 */
export interface ApiError {
  status:      number;
  error:       string;   // machine-readable code e.g. "NOT_FOUND", "VALIDATION_FAILED"
  message:     string;   // human-readable explanation
  path:        string;
  timestamp:   string;
  fieldErrors?: FieldError[];
}

export interface FieldError {
  field:   string;
  message: string;
}

// ─────────────────────────────────────────────────────────────────
// REQUEST TYPES
// ─────────────────────────────────────────────────────────────────

export interface LoginRequest {
  email:    string;
  password: string;
}

export interface RegisterRequest {
  name:           string;
  lastname:       string;
  email:          string;
  password:       string;
  phone:          string;
  cin:            string;
  birthDate:      string;    // ISO 8601: "1990-05-15"
  sex:            string;
  roles:          UserRole[];
  address?:       string;
  photo?:         string;
  licenseNumber?: string;    // required when roles includes ROLE_DRIVER
  salary?:        number;    // required when roles includes ROLE_ADMIN
}

export interface CompleteProfileRequest {
  cin:       string;
  phone:     string;
  birthDate: string;
  sex:       string;
  address?:  string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword:     string;
}

export interface ResetPasswordRequest {
  token:       string;
  newPassword: string;
}

// ─────────────────────────────────────────────────────────────────
// CONTEXT TYPE
// ─────────────────────────────────────────────────────────────────

export interface AuthContextType {
  user:            User | null;
  isLoading:       boolean;
  isAuthenticated: boolean;
  error:           string | null;
  login:           (email: string, password: string) => Promise<void>;
  register:        (data: RegisterRequest) => Promise<MessageResponse>;
  requestReset:    (email: string) => Promise<MessageResponse>;
  resetPassword:   (data: ResetPasswordRequest) => Promise<MessageResponse>;
  logout:          () => Promise<void>;
  refreshSession:  () => Promise<void>;
  clearError:      () => void;
}
