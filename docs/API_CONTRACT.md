# ProjectLinkUMS — Canonical API & RPC Contract

All sensitive mutations in **ProjectLinkUMS** execute through strongly-typed, transactional RPC methods enforcing caller identity, input bounds, and team capacity locks.

## 1. The 11 Canonical RPCs

| # | RPC Function | Parameters | Return | Transactional Behavior & Authorization |
|---|---|---|---|---|
| 1 | `save_my_profile` | `p_display_name`, `p_faculty`, `p_programme`, `p_year_of_study`, `p_bio`, `p_weekly_hours`, `p_preferred_project_types`, `p_discoverable`, `p_skills`, `p_interests`, `p_slots` | `void` / `Result<Unit>` | Validates caller session, name/faculty (2–120 chars), year (1–8), weekly hours (0–168), project types, and max 30 skills/interests/slots (`weekday` 1–7, `start_time < end_time`). Atomically replaces caller's `student_skills`, `student_interests`, and `availability_slots`. Sets `consent_at` when `p_discoverable = true` and clears it when `false`. |
| 2 | `create_project` | `p_title`, `p_description`, `p_project_type`, `p_slots_needed`, `p_min_weekly_hours`, `p_deadline`, `p_required_skills`, `p_interests`, `p_meeting_slots` | `uuid` / `Result<String>` | Requires caller to have a profile. Validates title (4–150), description (10–5000), type (`Assignment`, `Competition`, `Innovation`, `Community`, `Other`), slots (1–50), and weekly hours (0–168). Atomically inserts `projects`, `project_required_skills` (`mandatory`, `importance` 1–5), `project_interests`, `project_meeting_slots`, and the owner's `project_members` row (`member_role = 'owner'`). |
| 3 | `apply_to_project` | `p_project_id`, `p_note` | `uuid` / `Result<String>` | Locks target project, verifies `status = 'open'`, blocks self-application, checks `active_members < slots_needed`, prevents duplicate applications, inserts `applications(status='pending')`, and notifies owner. |
| 4 | `decide_application` | `p_application_id`, `p_decision` (`accepted` \| `declined`) | `void` / `Result<Unit>` | Verifies caller is the project owner and application is `pending`. When `accepted`, enforces `status = 'open'` and `active_members < slots_needed`, inserts `project_members(member_role='member', membership_status='active')`, syncs any pending invitation, and notifies applicant. |
| 5 | `withdraw_application` | `p_application_id` | `void` / `Result<Unit>` | Verifies caller is the applicant and status is `pending`; transitions status to `withdrawn`. |
| 6 | `invite_candidate` | `p_project_id`, `p_invitee_id`, `p_note` | `uuid` / `Result<String>` | Verifies caller owns the open project, checks available capacity, verifies invitee has `discoverable = true` and `consent_at IS NOT NULL`, inserts `project_invitations(status='pending')`, and notifies invitee. |
| 7 | `respond_invitation` | `p_invitation_id`, `p_decision` (`accepted` \| `declined`) | `void` / `Result<Unit>` | Verifies caller is the `invitee_id` (project owner cannot accept on invitee's behalf). On `accepted`, enforces open status and capacity lock, creates active `project_members` row, syncs any pending application, and notifies inviter. |
| 8 | `set_project_status` | `p_project_id`, `p_status` (`open` \| `closed` \| `completed`) | `void` / `Result<Unit>` | Verifies caller is the project owner and updates project lifecycle status. |
| 9 | `cancel_invitation` | `p_invitation_id` | `void` / `Result<Unit>` | Verifies caller is the project owner and invitation is `pending`; sets status to `cancelled` and notifies invitee. |
| 10 | `leave_project` | `p_project_id` | `void` / `Result<Unit>` | Verifies caller is an active non-owner member (`member_role = 'member'`) and sets `membership_status = 'left'`. |
| 11 | `mark_notification_read` | `p_notification_id` | `void` / `Result<Unit>` | Verifies `recipient_id` matches caller and records `read_at`. |

## 2. Additive Workspace, Feedback & Moderation Operations

- `createTask(projectId, title, description, priority, assigneeId, dueAt)` — Requires active team membership on `projectId` and `project.status != 'completed'`.
- `updateTaskStatus(taskId, newStatus)` — Moves Kanban task between `todo`, `in_progress`, `review`, and `done` (active team members only).
- `sendTeamMessage(projectId, content, attachmentName)` / `deleteTeamMessage(messageId)` — Gated strictly to active project members and owner.
- `submitBetaFeedback(taskCode, success, durationSeconds, difficulty1To5, comment)` — Inserts into `beta_test_results` (`T01`–`T05`).
- `submitReport(...)` / `resolveReportAsAdmin(...)` / `toggleProjectVisibilityAsAdmin(...)` — Least-privilege moderation workflow with mandatory audit notes.
