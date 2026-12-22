# FRD-02: Guided Onboarding Setup

**Primary File**: `app/src/main/java/com/example/ui/setup/GuidedSetupScreen.kt`

**Related Test Cases**: [`../test-cases/02-guided-setup.md`](../test-cases/02-guided-setup.md)

## 1. Purpose
Guide newly signed-in restaurant or shop owners through initial store configuration, security passcode creation, starter menu items, and initial dining tables before entering the main shell.

## 2. Trigger & Exit Rules
- Displayed automatically when `profile == null` or `profile.setupCompleted == false`.
- **Skip (`setup_skip_button`)**: Allows completing minimum onboarding (`setupCompleted = true`) so experienced or retail-only users can start immediately or configure later in Settings.

## 3. Functional Steps & UI Controls
1. **Store Profile & Security**:
   - Owner Name (`setup_owner_name`), Restaurant/Shop Name (`setup_restaurant_name`), Mobile Number (`setup_mobile_number`).
   - Optional Merchant UPI VPA (`setup_upi_id`, validated against `QrCodeUtils.isValidUpiId`).
   - Business Day Cut-off Time picker (`setup_biz_day_picker`, stored as `businessDayEndMinutes`).
   - App/Settings Passcode (`setup_passcode`) & confirmation (`setup_confirm_passcode`), hashed via PBKDF2-HMAC-SHA256 (`PinSecurity.hashPin`).
2. **Starter Categories & Menu Items**:
   - Quick category creation (`setup_category_input`, `setup_add_category_button`).
   - Starter menu item creation (`setup_add_item_button` launching `ItemEditorDialog`).
3. **Starter Dining Tables**:
   - Table name (`setup_table_name_input`), seat count, and quick add (`setup_add_table_button`).
4. **Completion (`setup_next_button`)**:
   - Persists `RestaurantProfile` with `setupCompleted = true` to `/users/{uid}` and enters the main `AppShell`.
