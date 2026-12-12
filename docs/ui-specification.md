# UI/UX Specification

## 1. Visual Design System
- **Theme Foundation:** Deep Navy (`#0F172A`) and Slate Charcoal (`#1E293B`) navigation shell paired with crisp neutral content cards (`#F8FAFC` / `#FFFFFF`) and strong contrast text (`#0F172A`, `#334155`).
- **Semantic Accents:**
  - Emergency Red (`#DC2626`) reserved strictly for Critical Severity (5), urgent warnings, `RED`/`SUSPENDED` risk badges, and critical actions.
  - Operational Amber (`#D97706`) for pending review, `YELLOW` risk, `UNAVAILABLE`, and moderate/serious attention.
  - Available Green (`#16A34A`) for `AVAILABLE` vehicles, `ACTIVE`/`GREEN` status, and completed confirmation banners.
  - Primary Action Blue (`#1D4ED8`) for primary dispatch/save buttons.

## 2. Screen Inventory by Role
- **Unauthenticated Shell:** Login screen (email/phone + password) and Public User Registration form.
- **Public User:** Overview Dashboard (with restriction banner if `SUSPENDED`), New Ambulance Request form (self or another patient, Dhaka Metro/Mirpur/Savar zone), Request Detail & Timeline view, History & Cancellation, Profile & Emergency Contact settings.
- **Call Operator:** Operator Dashboard, New Telephone Emergency Registration (no app user required, live potential-duplicate detection banner + suspicious flag option), Call History & Case Details.
- **Dispatcher:** Priority Operations Dashboard (Critical pending, All pending queue ordered by severity & time, Available ambulances, Active assignments, Unavailable queue, Risk warnings), Case Detail & Severity Override panel, Transaction-Safe Ambulance Assignment / Reassignment dialog (with destination hospital selection), Case Closure.
- **Ambulance Personnel:** Assigned Vehicle & Active Case view, Acknowledge & Field Progression actions (`En Route`, `Arrived`, `Patient Picked Up`, `Hospital Arrival`, `Complete`), Report Inability to Respond dialog (mandatory reason + vehicle availability toggle), Operational History.
- **Admin:** Control Overview & Operational Reports (aggregated counts without patient PII leakage), Users & Staff Management (create staff, activate/deactivate), Fleet & Personnel Roster Management, Hospital Directory Management, Account Risk & Misuse Investigation Console, Audit Log Viewer.

## 3. Mandatory Screen States
Every operational view implements explicit:
- **Loading state** (disabled controls + progress indicator during async DB operations)
- **Empty state** (informative message, e.g., *"No pending emergencies in the queue."*)
- **Error state** (inline banner / alert showing clean recoverable feedback; preserves user form input)
- **Success state** (confirmed only after database transaction commit)
- **Disabled state** (e.g. `New Request` disabled for `SUSPENDED` public user; invalid transitions disabled)
- **Validation state** (field-level feedback before/on submit)
