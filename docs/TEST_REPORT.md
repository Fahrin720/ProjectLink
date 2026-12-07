# ProjectLinkUMS — Verification & Test Report

## 1. Build & Compilation Verification
- **Command**: `compile_applet`
- **Status**: **PASSED** (`Build succeeded - the applet is compiled`)

## 2. Automated Test Suites Executed (`gradle :app:testDebugUnitTest`)
- **Command**: `gradle :app:testDebugUnitTest`
- **Status**: **PASSED** (`BUILD SUCCESSFUL in 19s`)
- **Unit Tests (`ExampleUnitTest.kt`)**:
  - Verifies 40% Skill Coverage + 25% Shared Interests + 20% `Asia/Kuching` Schedule Overlap + 15% Project Type Alignment weights.
  - Verifies mandatory skill eligibility screening (`mandatory = true` missing -> `isEligible = false`).
  - Verifies overlapping weekly intervals on the same weekday are merged before intersection calculation (preventing double-counting).
  - Verifies non-consenting profiles (`discoverable = false`) are excluded from candidate ranking.
- **Robolectric Integration Tests (`ExampleRobolectricTest.kt`)**:
  - Verifies application resource context (`app_name = "ProjectLinkUMS"`).
  - Executes the 15-step end-to-end integration journey across an in-memory Room SQLite database exercising all 11 canonical RPCs (`save_my_profile`, `create_project`, `apply_to_project`, `decide_application`, `withdraw_application`, `invite_candidate`, `respond_invitation`, `set_project_status`, `cancel_invitation`, `leave_project`, `mark_notification_read`), Kanban task creation/status updates, team chat messaging, beta feedback submission, and admin moderation report resolution.
