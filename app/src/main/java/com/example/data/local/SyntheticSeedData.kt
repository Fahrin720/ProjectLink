package com.example.data.local

object SyntheticSeedData {

    // Canonical test user IDs (Fictional UMS Personas for EIS '26 Demonstration)
    const val USER_AISYAH_ID = "11111111-1111-4111-8111-111111111101"
    const val USER_DANIEL_ID = "11111111-1111-4111-8111-111111111102"
    const val USER_NURUL_ID = "11111111-1111-4111-8111-111111111103"
    const val USER_HAFIZ_ID = "11111111-1111-4111-8111-111111111104"
    const val USER_ADMIN_ID = "11111111-1111-4111-8111-111111111199"

    // Canonical Project IDs
    const val PROJ_SHUTTLE_ID = "22222222-2222-4222-8222-222222222201"
    const val PROJ_REEF_ID = "22222222-2222-4222-8222-222222222202"
    const val PROJ_ECO_ID = "22222222-2222-4222-8222-222222222203"
    const val PROJ_FINTECH_ID = "22222222-2222-4222-8222-222222222204"

    // Exact 25 Skills from 04_SEED_CATALOGS.sql with deterministic UUIDs
    val skillsCatalog = listOf(
        SkillEntity("sk-01-uiux", "UI/UX Design", "Design"),
        SkillEntity("sk-02-figma", "Figma", "Design"),
        SkillEntity("sk-03-graphic", "Graphic Design", "Design"),
        SkillEntity("sk-04-frontend", "Frontend Development", "Programming"),
        SkillEntity("sk-05-backend", "Backend Development", "Programming"),
        SkillEntity("sk-06-js", "JavaScript", "Programming"),
        SkillEntity("sk-07-ts", "TypeScript", "Programming"),
        SkillEntity("sk-08-react", "React", "Programming"),
        SkillEntity("sk-09-nextjs", "Next.js", "Programming"),
        SkillEntity("sk-10-python", "Python", "Programming"),
        SkillEntity("sk-11-java", "Java", "Programming"),
        SkillEntity("sk-12-c", "C Programming", "Programming"),
        SkillEntity("sk-13-sql", "SQL", "Database"),
        SkillEntity("sk-14-dbdesign", "Database Design", "Database"),
        SkillEntity("sk-15-data", "Data Analysis", "Research"),
        SkillEntity("sk-16-research", "Research", "Research"),
        SkillEntity("sk-17-writing", "Academic Writing", "Research"),
        SkillEntity("sk-18-pres", "Presentation", "Communication"),
        SkillEntity("sk-19-speaking", "Public Speaking", "Communication"),
        SkillEntity("sk-20-pm", "Project Management", "Management"),
        SkillEntity("sk-21-pitching", "Pitching", "Business"),
        SkillEntity("sk-22-marketing", "Marketing", "Business"),
        SkillEntity("sk-23-content", "Content Writing", "Media"),
        SkillEntity("sk-24-video", "Video Editing", "Media"),
        SkillEntity("sk-25-photo", "Photography", "Media")
    )

    // Exact 17 Interests from 04_SEED_CATALOGS.sql with deterministic UUIDs
    val interestsCatalog = listOf(
        InterestEntity("in-01-tech", "Technology"),
        InterestEntity("in-02-innov", "Innovation"),
        InterestEntity("in-03-web", "Web Development"),
        InterestEntity("in-04-mobile", "Mobile Development"),
        InterestEntity("in-05-ai", "Artificial Intelligence"),
        InterestEntity("in-06-ds", "Data Science"),
        InterestEntity("in-07-hack", "Hackathon"),
        InterestEntity("in-08-entrep", "Entrepreneurship"),
        InterestEntity("in-09-sust", "Sustainability"),
        InterestEntity("in-10-edu", "Education"),
        InterestEntity("in-11-env", "Environment"),
        InterestEntity("in-12-comm", "Community Service"),
        InterestEntity("in-13-res", "Research"),
        InterestEntity("in-14-design", "Design"),
        InterestEntity("in-15-biz", "Business"),
        InterestEntity("in-16-game", "Gaming"),
        InterestEntity("in-17-health", "Health & Wellbeing")
    )

    val umsFaculties = listOf(
        "Faculty of Computing and Informatics (FCI)",
        "Faculty of Engineering (FKJ)",
        "Faculty of Science and Natural Resources (FSSA)",
        "Faculty of Business, Economics and Accountancy (FPEP)",
        "Faculty of Psychology and Education (FPPS)",
        "Faculty of Medicine and Health Sciences (FPSK)",
        "Faculty of Sustainable Agriculture (FPL)",
        "Labuan International Campus (FKI / FKAL)"
    )

    val validProjectTypes = listOf(
        "Assignment",
        "Competition",
        "Innovation",
        "Community",
        "Other"
    )

    suspend fun seedIfEmpty(dao: ProjectLinkDao) {
        dao.insertSkills(skillsCatalog)
        dao.insertInterests(interestsCatalog)

        if (dao.countUsers() > 0) return

        val now = System.currentTimeMillis()

        // 1. Seed Accounts (No real people; clearly marked synthetic demo personas)
        val users = listOf(
            UserAccountEntity(
                id = USER_AISYAH_ID,
                email = "aisyah.fci@demo.ums.edu.my",
                passwordHash = "demo-hash-aisyah",
                role = "student",
                isSyntheticDemo = true,
                personaBadge = "Student A • Project Owner (FCI Year 3)",
                createdAt = now - 86400_000L * 10
            ),
            UserAccountEntity(
                id = USER_DANIEL_ID,
                email = "daniel.fci@demo.ums.edu.my",
                passwordHash = "demo-hash-daniel",
                role = "student",
                isSyntheticDemo = true,
                personaBadge = "Student B • UI/UX & Frontend (FCI Year 2)",
                createdAt = now - 86400_000L * 9
            ),
            UserAccountEntity(
                id = USER_NURUL_ID,
                email = "nurul.fssa@demo.ums.edu.my",
                passwordHash = "demo-hash-nurul",
                role = "student",
                isSyntheticDemo = true,
                personaBadge = "Student C • Data Science & Eco (FSSA Year 3)",
                createdAt = now - 86400_000L * 8
            ),
            UserAccountEntity(
                id = USER_HAFIZ_ID,
                email = "hafiz.fci@demo.ums.edu.my",
                passwordHash = "demo-hash-hafiz",
                role = "student",
                isSyntheticDemo = true,
                personaBadge = "Student D • Privacy Opt-Out (FCI Year 2)",
                createdAt = now - 86400_000L * 7
            ),
            UserAccountEntity(
                id = USER_ADMIN_ID,
                email = "moderator@demo.ums.edu.my",
                passwordHash = "demo-hash-admin",
                role = "admin",
                isSyntheticDemo = true,
                personaBadge = "Moderator • Platform Trust & Beta Analytics",
                createdAt = now - 86400_000L * 14
            )
        )
        dao.insertUsers(users)

        // 2. Seed Normalized Profiles
        val profiles = listOf(
            ProfileEntity(
                id = USER_AISYAH_ID,
                displayName = "Aisyah Hakim (Synthetic Demo)",
                faculty = "Faculty of Computing and Informatics (FCI)",
                programme = "HC00 — Software Engineering",
                yearOfStudy = 3,
                bio = "[Fictional Demo Profile] Passionate about building campus mobility tools, Next.js/TypeScript web platforms, and relational database architecture for EIS '26.",
                weeklyHours = 14,
                preferredProjectTypesCsv = "Innovation,Competition,Assignment",
                discoverable = true,
                consentAt = now - 86400_000L * 10,
                createdAt = now - 86400_000L * 10,
                updatedAt = now - 86400_000L * 2
            ),
            ProfileEntity(
                id = USER_DANIEL_ID,
                displayName = "Daniel Wong (Synthetic Demo)",
                faculty = "Faculty of Computing and Informatics (FCI)",
                programme = "HC12 — Multimedia Technology",
                yearOfStudy = 2,
                bio = "[Fictional Demo Profile] UI/UX designer and React/TypeScript frontend builder. Looking for interdisciplinary UMS hackathon and innovation teams.",
                weeklyHours = 12,
                preferredProjectTypesCsv = "Innovation,Competition",
                discoverable = true,
                consentAt = now - 86400_000L * 9,
                createdAt = now - 86400_000L * 9,
                updatedAt = now - 86400_000L * 1
            ),
            ProfileEntity(
                id = USER_NURUL_ID,
                displayName = "Nurul Izzah (Synthetic Demo)",
                faculty = "Faculty of Science and Natural Resources (FSSA)",
                programme = "HS07 — Environmental Science & Data Analytics",
                yearOfStudy = 3,
                bio = "[Fictional Demo Profile] Specializes in Python data analysis, marine conservation datasets in Sabah, and research presentations.",
                weeklyHours = 10,
                preferredProjectTypesCsv = "Competition,Community,Innovation",
                discoverable = true,
                consentAt = now - 86400_000L * 8,
                createdAt = now - 86400_000L * 8,
                updatedAt = now - 86400_000L * 1
            ),
            ProfileEntity(
                id = USER_HAFIZ_ID,
                displayName = "Hafiz Rahman (Synthetic Demo - Private)",
                faculty = "Faculty of Computing and Informatics (FCI)",
                programme = "HC13 — Network Engineering",
                yearOfStudy = 2,
                bio = "[Fictional Demo Profile] Currently focusing on coursework; opted out of public student directory discovery.",
                weeklyHours = 8,
                preferredProjectTypesCsv = "Assignment",
                discoverable = false,
                consentAt = null,
                createdAt = now - 86400_000L * 7,
                updatedAt = now - 86400_000L * 3
            ),
            ProfileEntity(
                id = USER_ADMIN_ID,
                displayName = "Dr. Faridah Moderator (Synthetic Admin)",
                faculty = "Faculty of Computing and Informatics (FCI)",
                programme = "Platform Governance & EIS '26 Coordinator",
                yearOfStudy = 4,
                bio = "[Fictional Moderator Account] Least-privilege platform moderator reviewing community reports and anonymised beta task metrics.",
                weeklyHours = 6,
                preferredProjectTypesCsv = "Innovation,Community",
                discoverable = false,
                consentAt = null,
                createdAt = now - 86400_000L * 14,
                updatedAt = now - 86400_000L * 5
            )
        )
        dao.insertProfiles(profiles)

        // 3. Seed Student Skills (Normalized M:N)
        dao.insertStudentSkills(
            listOf(
                // Aisyah
                StudentSkillEntity(USER_AISYAH_ID, "sk-05-backend", "advanced"),
                StudentSkillEntity(USER_AISYAH_ID, "sk-07-ts", "advanced"),
                StudentSkillEntity(USER_AISYAH_ID, "sk-09-nextjs", "advanced"),
                StudentSkillEntity(USER_AISYAH_ID, "sk-13-sql", "advanced"),
                StudentSkillEntity(USER_AISYAH_ID, "sk-20-pm", "intermediate"),
                // Daniel
                StudentSkillEntity(USER_DANIEL_ID, "sk-01-uiux", "advanced"),
                StudentSkillEntity(USER_DANIEL_ID, "sk-02-figma", "advanced"),
                StudentSkillEntity(USER_DANIEL_ID, "sk-04-frontend", "advanced"),
                StudentSkillEntity(USER_DANIEL_ID, "sk-08-react", "intermediate"),
                StudentSkillEntity(USER_DANIEL_ID, "sk-07-ts", "intermediate"),
                StudentSkillEntity(USER_DANIEL_ID, "sk-21-pitching", "intermediate"),
                // Nurul
                StudentSkillEntity(USER_NURUL_ID, "sk-10-python", "advanced"),
                StudentSkillEntity(USER_NURUL_ID, "sk-15-data", "advanced"),
                StudentSkillEntity(USER_NURUL_ID, "sk-16-research", "advanced"),
                StudentSkillEntity(USER_NURUL_ID, "sk-18-pres", "advanced"),
                StudentSkillEntity(USER_NURUL_ID, "sk-17-writing", "intermediate"),
                // Hafiz (Private)
                StudentSkillEntity(USER_HAFIZ_ID, "sk-11-java", "intermediate"),
                StudentSkillEntity(USER_HAFIZ_ID, "sk-13-sql", "intermediate")
            )
        )

        // 4. Seed Student Interests (Normalized M:N)
        dao.insertStudentInterests(
            listOf(
                StudentInterestEntity(USER_AISYAH_ID, "in-01-tech"),
                StudentInterestEntity(USER_AISYAH_ID, "in-02-innov"),
                StudentInterestEntity(USER_AISYAH_ID, "in-03-web"),
                StudentInterestEntity(USER_AISYAH_ID, "in-07-hack"),

                StudentInterestEntity(USER_DANIEL_ID, "in-02-innov"),
                StudentInterestEntity(USER_DANIEL_ID, "in-03-web"),
                StudentInterestEntity(USER_DANIEL_ID, "in-04-mobile"),
                StudentInterestEntity(USER_DANIEL_ID, "in-14-design"),
                StudentInterestEntity(USER_DANIEL_ID, "in-07-hack"),

                StudentInterestEntity(USER_NURUL_ID, "in-05-ai"),
                StudentInterestEntity(USER_NURUL_ID, "in-06-ds"),
                StudentInterestEntity(USER_NURUL_ID, "in-09-sust"),
                StudentInterestEntity(USER_NURUL_ID, "in-11-env"),
                StudentInterestEntity(USER_NURUL_ID, "in-13-res"),

                StudentInterestEntity(USER_HAFIZ_ID, "in-01-tech")
            )
        )

        // 5. Seed Weekly Availability Slots (Asia/Kuching 1=Mon..7=Sun)
        dao.insertAvailabilitySlots(
            listOf(
                // Aisyah
                AvailabilitySlotEntity("av-a1", USER_AISYAH_ID, 3, "14:00", "17:00"), // Wed 14-17
                AvailabilitySlotEntity("av-a2", USER_AISYAH_ID, 6, "09:30", "13:00"), // Sat 09:30-13:00
                // Daniel
                AvailabilitySlotEntity("av-d1", USER_DANIEL_ID, 3, "14:00", "16:30"), // Wed 14:00-16:30
                AvailabilitySlotEntity("av-d2", USER_DANIEL_ID, 6, "10:00", "13:00"), // Sat 10:00-13:00
                AvailabilitySlotEntity("av-d3", USER_DANIEL_ID, 7, "15:00", "18:00"), // Sun 15:00-18:00
                // Nurul
                AvailabilitySlotEntity("av-n1", USER_NURUL_ID, 2, "16:00", "18:00"), // Tue 16:00-18:00
                AvailabilitySlotEntity("av-n2", USER_NURUL_ID, 6, "10:00", "12:30"), // Sat 10:00-12:30
                // Hafiz
                AvailabilitySlotEntity("av-h1", USER_HAFIZ_ID, 5, "09:00", "11:00")
            )
        )

        // 6. Seed Projects
        val projects = listOf(
            ProjectEntity(
                id = PROJ_SHUTTLE_ID,
                ownerId = USER_AISYAH_ID,
                title = "Kinabalu Smart Campus Shuttle Tracker",
                description = "Building a real-time UMS campus bus arrival & route occupancy web/mobile companion for FCI,residential colleges (Kolej Kediaman E, CD, AB), and library stops. Seeking UI/UX designer and React/TypeScript frontend collaborator for EIS '26 showcase.",
                projectType = "Innovation",
                slotsNeeded = 3,
                minWeeklyHours = 8,
                status = "open",
                deadline = "2026-12-15",
                createdAt = now - 86400_000L * 6,
                updatedAt = now - 86400_000L * 1
            ),
            ProjectEntity(
                id = PROJ_REEF_ID,
                ownerId = USER_AISYAH_ID,
                title = "Borneo Reef AI Coral Bleaching Detector",
                description = "Interdisciplinary FCI x FSSA competition project analyzing Kota Kinabalu marine park reef imagery with Python data pipelines and interactive web dashboards.",
                projectType = "Competition",
                slotsNeeded = 2,
                minWeeklyHours = 6,
                status = "open",
                deadline = "2026-11-30",
                createdAt = now - 86400_000L * 5,
                updatedAt = now - 86400_000L * 1
            ),
            ProjectEntity(
                id = PROJ_ECO_ID,
                ownerId = USER_NURUL_ID,
                title = "Sepanggar Bay Zero-Waste Campus Initiative",
                description = "Community sustainability tracker and recycling point locator across UMS faculties with student engagement analytics and pitch deck.",
                projectType = "Community",
                slotsNeeded = 3,
                minWeeklyHours = 5,
                status = "open",
                deadline = "2027-01-20",
                createdAt = now - 86400_000L * 4,
                updatedAt = now - 86400_000L * 1
            ),
            ProjectEntity(
                id = PROJ_FINTECH_ID,
                ownerId = USER_DANIEL_ID,
                title = "UMS Student Micro-Grant & Club Budget Portal",
                description = "Transparent budgeting and receipt workflow prototype for student associations and faculty clubs. Looking for SQL database designer and backend developer.",
                projectType = "Assignment",
                slotsNeeded = 2,
                minWeeklyHours = 6,
                status = "open",
                deadline = "2026-12-05",
                createdAt = now - 86400_000L * 3,
                updatedAt = now - 86400_000L * 1
            )
        )
        dao.insertProjects(projects)

        // 7. Seed Project Required Skills
        dao.insertProjectRequiredSkills(
            listOf(
                // Shuttle Tracker (Matches Daniel strongly!)
                ProjectRequiredSkillEntity(PROJ_SHUTTLE_ID, "sk-01-uiux", mandatory = true, importance = 5),
                ProjectRequiredSkillEntity(PROJ_SHUTTLE_ID, "sk-02-figma", mandatory = false, importance = 4),
                ProjectRequiredSkillEntity(PROJ_SHUTTLE_ID, "sk-08-react", mandatory = true, importance = 5),
                ProjectRequiredSkillEntity(PROJ_SHUTTLE_ID, "sk-07-ts", mandatory = false, importance = 4),

                // Borneo Reef AI (Matches Nurul strongly!)
                ProjectRequiredSkillEntity(PROJ_REEF_ID, "sk-10-python", mandatory = true, importance = 5),
                ProjectRequiredSkillEntity(PROJ_REEF_ID, "sk-15-data", mandatory = true, importance = 5),
                ProjectRequiredSkillEntity(PROJ_REEF_ID, "sk-18-pres", mandatory = false, importance = 3),

                // Sepanggar Eco Initiative
                ProjectRequiredSkillEntity(PROJ_ECO_ID, "sk-01-uiux", mandatory = false, importance = 4),
                ProjectRequiredSkillEntity(PROJ_ECO_ID, "sk-04-frontend", mandatory = false, importance = 4),
                ProjectRequiredSkillEntity(PROJ_ECO_ID, "sk-21-pitching", mandatory = false, importance = 3),

                // Club Budget Portal (Matches Aisyah strongly!)
                ProjectRequiredSkillEntity(PROJ_FINTECH_ID, "sk-05-backend", mandatory = true, importance = 5),
                ProjectRequiredSkillEntity(PROJ_FINTECH_ID, "sk-13-sql", mandatory = true, importance = 5),
                ProjectRequiredSkillEntity(PROJ_FINTECH_ID, "sk-09-nextjs", mandatory = false, importance = 4)
            )
        )

        // 8. Seed Project Interests
        dao.insertProjectInterests(
            listOf(
                ProjectInterestEntity(PROJ_SHUTTLE_ID, "in-02-innov"),
                ProjectInterestEntity(PROJ_SHUTTLE_ID, "in-03-web"),
                ProjectInterestEntity(PROJ_SHUTTLE_ID, "in-04-mobile"),
                ProjectInterestEntity(PROJ_SHUTTLE_ID, "in-14-design"),

                ProjectInterestEntity(PROJ_REEF_ID, "in-05-ai"),
                ProjectInterestEntity(PROJ_REEF_ID, "in-06-ds"),
                ProjectInterestEntity(PROJ_REEF_ID, "in-11-env"),
                ProjectInterestEntity(PROJ_REEF_ID, "in-13-res"),

                ProjectInterestEntity(PROJ_ECO_ID, "in-09-sust"),
                ProjectInterestEntity(PROJ_ECO_ID, "in-11-env"),
                ProjectInterestEntity(PROJ_ECO_ID, "in-12-comm"),

                ProjectInterestEntity(PROJ_FINTECH_ID, "in-01-tech"),
                ProjectInterestEntity(PROJ_FINTECH_ID, "in-03-web"),
                ProjectInterestEntity(PROJ_FINTECH_ID, "in-15-biz")
            )
        )

        // 9. Seed Project Meeting Slots
        dao.insertProjectMeetingSlots(
            listOf(
                ProjectMeetingSlotEntity("ms-s1", PROJ_SHUTTLE_ID, 3, "14:30", "16:00"), // Wed 14:30-16:00
                ProjectMeetingSlotEntity("ms-s2", PROJ_SHUTTLE_ID, 6, "10:00", "12:00"), // Sat 10:00-12:00

                ProjectMeetingSlotEntity("ms-r1", PROJ_REEF_ID, 6, "10:00", "12:00"),    // Sat 10:00-12:00

                ProjectMeetingSlotEntity("ms-e1", PROJ_ECO_ID, 6, "10:30", "12:00"),     // Sat 10:30-12:00

                ProjectMeetingSlotEntity("ms-f1", PROJ_FINTECH_ID, 3, "15:00", "16:30")  // Wed 15:00-16:30
            )
        )

        // 10. Seed Project Members (Owners + 1 active collaboration so Workspace & Chat work out-of-the-box)
        dao.insertProjectMembers(
            listOf(
                ProjectMemberEntity(PROJ_SHUTTLE_ID, USER_AISYAH_ID, "owner", "active", now - 86400_000L * 6),
                ProjectMemberEntity(PROJ_SHUTTLE_ID, USER_NURUL_ID, "member", "active", now - 86400_000L * 3),

                ProjectMemberEntity(PROJ_REEF_ID, USER_AISYAH_ID, "owner", "active", now - 86400_000L * 5),

                ProjectMemberEntity(PROJ_ECO_ID, USER_NURUL_ID, "owner", "active", now - 86400_000L * 4),
                ProjectMemberEntity(PROJ_ECO_ID, USER_DANIEL_ID, "member", "active", now - 86400_000L * 2),

                ProjectMemberEntity(PROJ_FINTECH_ID, USER_DANIEL_ID, "owner", "active", now - 86400_000L * 3)
            )
        )

        // 11. Seed Applications & Invitations for immediate interactive review
        dao.upsertApplications(
            listOf(
                ApplicationEntity(
                    id = "app-daniel-shuttle",
                    projectId = PROJ_SHUTTLE_ID,
                    applicantId = USER_DANIEL_ID,
                    note = "Hi Aisyah! I designed interactive Figma transit maps in HC12 and have Wed/Sat overlap. Would love to join as UI/UX & React lead!",
                    status = "pending",
                    createdAt = now - 3600_000L * 5
                )
            )
        )

        dao.upsertInvitations(
            listOf(
                ProjectInvitationEntity(
                    id = "inv-aisyah-to-nurul-reef",
                    projectId = PROJ_REEF_ID,
                    inviterId = USER_AISYAH_ID,
                    inviteeId = USER_NURUL_ID,
                    note = "Hi Nurul, your Python & marine environmental analytics profile is a 96% match for Borneo Reef AI. Join us for the competition!",
                    status = "pending",
                    createdAt = now - 3600_000L * 4
                )
            )
        )

        // 12. Seed Kanban Tasks forKinabalu Smart Campus Shuttle Tracker
        dao.insertTasks(
            listOf(
                ProjectTaskEntity(
                    id = "task-1",
                    projectId = PROJ_SHUTTLE_ID,
                    creatorId = USER_AISYAH_ID,
                    assigneeId = USER_AISYAH_ID,
                    title = "Verify Full 16-Entity Normalized Schema & RPC Locks",
                    description = "Ensure save_my_profile, decide_application, and respond_invitation enforce capacity locks.",
                    priority = "Critical",
                    status = "done",
                    dueAt = "2026-11-04",
                    position = 1,
                    createdAt = now - 86400_000L * 3
                ),
                ProjectTaskEntity(
                    id = "task-2",
                    projectId = PROJ_SHUTTLE_ID,
                    creatorId = USER_AISYAH_ID,
                    assigneeId = USER_NURUL_ID,
                    title = "Collect Peak-Hour Bus Stop Telemetry at FCI & Kolej E",
                    description = "Tabulate weekday morning and afternoon wait intervals in Asia/Kuching timezone.",
                    priority = "High",
                    status = "in_progress",
                    dueAt = "2026-11-10",
                    position = 2,
                    createdAt = now - 86400_000L * 2
                ),
                ProjectTaskEntity(
                    id = "task-3",
                    projectId = PROJ_SHUTTLE_ID,
                    creatorId = USER_AISYAH_ID,
                    assigneeId = null,
                    title = "High-Contrast Mobile Route Map & Live ETA Cards",
                    description = "Design accessible commuter view for UMS students waiting under rain shelters.",
                    priority = "High",
                    status = "todo",
                    dueAt = "2026-11-14",
                    position = 3,
                    createdAt = now - 86400_000L * 1
                ),
                ProjectTaskEntity(
                    id = "task-4",
                    projectId = PROJ_SHUTTLE_ID,
                    creatorId = USER_NURUL_ID,
                    assigneeId = USER_AISYAH_ID,
                    title = "Prepare EIS '26 3-Minute Pitch & Demo Walkthrough",
                    description = "Highlight explainable matching breakdown and mutual consent team formation.",
                    priority = "Medium",
                    status = "review",
                    dueAt = "2026-11-04",
                    position = 4,
                    createdAt = now - 3600_000L * 12
                )
            )
        )

        // 13. Seed Team Chat Messages
        dao.insertMessages(
            listOf(
                ProjectMessageEntity(
                    id = "msg-1",
                    projectId = PROJ_SHUTTLE_ID,
                    senderId = USER_AISYAH_ID,
                    senderName = "Aisyah Hakim (Synthetic Demo)",
                    content = "Welcome to the Kinabalu Shuttle Tracker workspace! I've posted our initial milestones on the Kanban board.",
                    createdAt = now - 3600_000L * 20,
                    updatedAt = now - 3600_000L * 20
                ),
                ProjectMessageEntity(
                    id = "msg-2",
                    projectId = PROJ_SHUTTLE_ID,
                    senderId = USER_NURUL_ID,
                    senderName = "Nurul Izzah (Synthetic Demo)",
                    content = "Thanks Aisyah! I uploaded the FCI-to-Library route interval timings. Daniel also just applied to handle the UI/UX map!",
                    attachmentName = "ums_shuttle_intervals_v1.csv",
                    createdAt = now - 3600_000L * 8,
                    updatedAt = now - 3600_000L * 8
                )
            )
        )

        // 14. Seed Notifications
        dao.insertNotifications(
            listOf(
                NotificationEntity(
                    id = "notif-1",
                    recipientId = USER_AISYAH_ID,
                    eventType = "application_received",
                    targetType = "application",
                    targetId = "app-daniel-shuttle",
                    title = "New Project Application",
                    summary = "Daniel Wong applied to Kinabalu Smart Campus Shuttle Tracker.",
                    readAt = null,
                    createdAt = now - 3600_000L * 5
                ),
                NotificationEntity(
                    id = "notif-2",
                    recipientId = USER_NURUL_ID,
                    eventType = "project_invitation",
                    targetType = "invitation",
                    targetId = "inv-aisyah-to-nurul-reef",
                    title = "Project Invitation Received",
                    summary = "Aisyah Hakim invited you to join Borneo Reef AI Coral Bleaching Detector.",
                    readAt = null,
                    createdAt = now - 3600_000L * 4
                )
            )
        )

        // 15. Seed Synthetic Beta Test Feedback (Explicitly labeled as synthetic fixture)
        dao.insertBetaResults(
            listOf(
                BetaTestResultEntity(
                    id = "beta-1",
                    testerId = USER_AISYAH_ID,
                    taskCode = "T01",
                    success = true,
                    durationSeconds = 95,
                    difficulty1To5 = 1,
                    comment = "[Synthetic Fixture] Onboarding wizard saved normalized skills, interests, and Asia/Kuching slots smoothly.",
                    createdAt = now - 86400_000L * 2
                ),
                BetaTestResultEntity(
                    id = "beta-2",
                    testerId = USER_DANIEL_ID,
                    taskCode = "T03",
                    success = true,
                    durationSeconds = 64,
                    difficulty1To5 = 2,
                    comment = "[Synthetic Fixture] Explainable match breakdown clearly showed 40/25/20/15 weights and exact Saturday 10:00-12:00 overlap.",
                    createdAt = now - 86400_000L * 1
                )
            )
        )

        // 16. Seed Sample Moderation Report
        dao.insertReports(
            listOf(
                ReportEntity(
                    id = "rep-1",
                    reporterId = USER_DANIEL_ID,
                    targetType = "project",
                    targetId = PROJ_FINTECH_ID,
                    targetLabel = "Sample Quality Check — UMS Student Micro-Grant Portal",
                    reason = "Clarify External Data Policy",
                    details = "[Synthetic Moderation Fixture] Please verify that club budget sample spreadsheets use strictly synthetic data.",
                    status = "open",
                    createdAt = now - 3600_000L * 10
                )
            )
        )
    }
}
