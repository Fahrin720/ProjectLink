# ProjectLinkUMS — Security, Privacy & Access Control Review

## 1. Access Control Matrix (16 Core Entities + 4 Additive Tables)

| Entity / Table | Read Access | Write / Mutation Path | Privacy & Security Guarantees |
|---|---|---|---|
| `users` | Self / Session check | Controlled Auth registration | No raw passwords stored; `role = 'admin'` cannot be self-assigned during sign-up. |
| `profiles` | Self, opted-in (`discoverable=true AND consent_at != null`), or project collaborator | `save_my_profile` RPC only | No matriculation number, phone number, or personal email stored in public profile rows. |
| `skills`, `interests` | Authenticated users | Seeded catalog | Controlled UUID catalog; prevents arbitrary tag injection. |
| `student_skills`, `student_interests`, `availability_slots` | Same visibility as parent `profiles` row | `save_my_profile` RPC transaction | Scoped strictly to authenticated caller's UID. |
| `projects`, `project_required_skills`, `project_interests`, `project_meeting_slots` | Open projects or participant/owner | `create_project` & `set_project_status` RPCs | Only project owner can mutate status or requirements. |
| `applications` | Applicant or project owner | `apply_to_project`, `decide_application`, `withdraw_application` | Unique `(project_id, applicant_id)`; owner cannot self-apply; non-owners cannot accept/decline. |
| `project_invitations` | Inviter, invitee, or project owner | `invite_candidate`, `respond_invitation`, `cancel_invitation` | Invitee must have `discoverable = true`; only invitee can accept/decline their own invitation. |
| `project_members` | Active team members & project owner | Created atomically via `create_project`, `decide_application`, `respond_invitation` | Enforces `active_members < slots_needed` inside database transaction. |
| `project_tasks`, `project_messages` | Active team members & project owner only | Team workspace methods | Non-members are strictly rejected from reading or posting tasks/messages. |
| `notifications` | `recipient_id == currentUserId` | System RPC triggers & `mark_notification_read` | Strictly isolated per recipient. |
| `beta_test_results` | Tester (own rows) & Admin (aggregate summary) | `submitBetaFeedback` (`T01`–`T05`) | Synthetic fixtures are explicitly labeled; no PII required. |
| `reports` | Reporter & Admin Moderator | `submitReport`, `resolveReportAsAdmin` | Admin actions require explicit audit note. |

## 2. Verified Negative Authorization Cases

1. **Self-Application Blocked**: Project owner attempting `apply_to_project` on their own project is rejected.
2. **Duplicate Application Blocked**: Submitting a second application for the same `(project_id, applicant_id)` is rejected.
3. **Cross-User Decision Blocked**: Student C attempting `decide_application` on Student B's application to Student A's project is rejected.
4. **Opt-Out Discovery Enforced**: Student D (`discoverable = false`, `consent_at = null`) is excluded from `rankCandidatesForProject`, hidden from the public directory, and cannot be targeted by `invite_candidate`.
5. **Capacity Overflow Blocked**: Accepting an application or sending an invitation when `active_members >= slots_needed` fails atomically.
6. **Workspace Isolation Enforced**: Non-member attempting `sendTeamMessage` or `createTask` on a project is rejected.
7. **Admin Privilege Escalation Blocked**: Normal student attempting `toggleProjectVisibilityAsAdmin` or `resolveReportAsAdmin` is rejected.
