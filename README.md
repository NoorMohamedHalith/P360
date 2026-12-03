# Professor360 — Android Application

Native Android application (Kotlin + Jetpack Compose + Material 3) for **Professor360**, the multi-tenant educational management and IQAC automation SaaS platform.

## Download Android APK (Install on Mobile)
- **Signed APK (`v1.0.0`, 12.7 MB)**: [Download Professor360-v1.0.0.apk](https://github.com/NoorMohamedHalith/P360/releases/download/v1.0.0/Professor360-v1.0.0.apk)
- **Interactive Desktop Mobile Preview**: Run `run_mobile_preview.bat` or `Mobile Preview/run_mobile_preview.bat`.

## Architecture & Modules
- `core/designsystem`: Material 3 theme (`NavyPrimary`, `IndigoAccent`, `TealSecondary`, neutral Slate surfaces), typography, spacing tokens, semantic status badges (icon + label), KPI cards, approval workflow timeline, reusable file/camera evidence upload card, and standard UI states (`LoadingStateView`, `EmptyStateView`, `ErrorStateView`, `AccessDeniedView`, `LogoutConfirmationDialog`, `SessionExpiredDialog`, `SuccessConfirmationDialog`).
- `core/model`: DTOs and domain enums (`UserRole`, `AcademicStatus`, `SubscriptionStatus`, `ActivityCategoryOption`) aligned with the QA backend.
- `core/network`: `Professor360Api` (Retrofit + OkHttp), `TokenManager` (DataStore), automatic JWT Bearer injection & refresh (`/auth/refresh/`), and structured offline/HTTP error mapping.
- `features/common`: Splash, Institution Selection (`/colleges/public/`), Institutional Login, Super Admin Login, Forgot/Reset Password, Account Activation, Profile, Change Password, Notifications, Help & Support, Settings.
- `features/superadmin`: Platform administration dashboard, multi-step Institution Registration wizard, Institution Details & Activation/Suspension, Subscription Plans & Status (strictly isolated from institutional academic data).
- `features/management`: 3-stage onboarding workflow (Stage 1: Subscription plan selection & checkout -> Stage 2: One-time IQAC Coordinator creation that disappears permanently after completion -> Stage 3: Management Overview, Department Performance, Billing/Payments/Invoices).
- `features/verification`: Shared role-scoped workspaces for IQAC Coordinator, HOD, and Department In-charge (verification queue, evidence viewer, approve/request correction, IQAC user creation with registered department selector, department & faculty lists, filtered reports).
- `features/faculty`: Faculty dashboard, activity list with status filters, 16-category Add/Edit Activity form with File Picker & Camera Capture (`FileProvider`), and submission timeline.

## Backend Configuration
Configured in `app/build.gradle.kts` (`BuildConfig.BASE_API_URL`):
- QA Backend: `https://professor360-qa-backend.vercel.app/api/v1/`

## Build & Test
```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```
