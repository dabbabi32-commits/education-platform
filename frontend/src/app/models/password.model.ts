// Forgot password flow (backend: /auth/password/...)

// Step 1 answer: masked email of the account, e.g. *****abc@gmail.com
export interface PasswordHintResponse {
  maskedEmail: string;
}

// Step 2: account name + the full email used when the account was created
export interface ForgotPasswordRequest {
  accountName: string;
  email: string;
}

// GET /auth/password/reset-info?token=... (what the page opened from the email link shows)
export interface ResetInfo {
  accountName: string;
}

// Step 3: the token from the link + the new password
export interface ResetPasswordRequest {
  token: string;
  newPassword: string;
}
