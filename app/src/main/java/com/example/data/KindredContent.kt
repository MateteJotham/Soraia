package com.example.data

import java.util.Calendar

enum class NewsTopic(val label: String) {
    ALL("All"),
    SOCIAL_SAFETY("Social & Apps"),
    PARENTAL_TOOLS("Parental Tools"),
    AI_SCHOOL("AI & School"),
    POLICY("Age Trends")
}

data class NewsDigestItem(
    val id: String,
    val title: String,
    val dateLabel: String,
    val topic: NewsTopic,
    val regionNote: String,
    val summary: String,
    val whyItMatters: String,
    val actionLabel: String,
    val targetGuideId: String? = null,
    val externalUrl: String? = null
)

data class ParentingTipItem(
    val id: String,
    val category: String,
    val title: String,
    val body: String,
    val quickAction: String
)

data class ConversationScript(
    val id: String,
    val scenario: String,
    val ageTag: String,
    val opener: String,
    val followUp: String,
    val avoidLine: String
)

data class ReadinessMilestone(
    val ageBand: String,
    val stageTitle: String,
    val skills: List<String>,
    val parentFocus: String
)

data class SecurityAuditStep(
    val stepKey: String,
    val title: String,
    val detail: String
)

object KindredContent {

    val newsDigests: List<NewsDigestItem> = listOf(
        NewsDigestItem(
            id = "news_meta_teen_dec2026",
            title = "Meta expands Instagram & Facebook teen safety controls",
            dateLabel = "Dec 2026",
            topic = NewsTopic.SOCIAL_SAFETY,
            regionNote = "Regional rollout varies by country",
            summary = "Updated teen safety options add clearer break reminders, expanded feed/algorithm topic controls, and upcoming Night/School Mode scheduling alongside existing daily reminders.",
            whyItMatters = "Gives families one consistent way to quiet feeds during homework and sleep hours without taking the phone away abruptly.",
            actionLabel = "Review Instagram & Facebook checklists",
            targetGuideId = "guide_instagram",
            externalUrl = GuideCatalog.META_FAMILY_CENTER_URL
        ),
        NewsDigestItem(
            id = "news_google_ask_fl_dec2026",
            title = "Google introduces conversational \"Ask Family Link\" guidance",
            dateLabel = "Dec 2026",
            topic = NewsTopic.PARENTAL_TOOLS,
            regionNote = "Initial U.S. rollout",
            summary = "Parents can ask plain-language setup questions inside Google Family Link to locate downtime, app approval, and content filtering controls faster.",
            whyItMatters = "Lowers the friction of finding nested OS settings when a child gets a new phone or asks for a new app.",
            actionLabel = "Check Family Link setup",
            targetGuideId = "guide_family_link",
            externalUrl = GuideCatalog.FAMILY_LINK_URL
        ),
        NewsDigestItem(
            id = "news_kids_ai_school_dec2026",
            title = "Kids AI & school guardrails: review supervised chat defaults",
            dateLabel = "Dec 2026",
            topic = NewsTopic.AI_SCHOOL,
            regionNote = "Global guidance digest",
            summary = "Schools and platforms are updating default AI chat access, citation expectations, and history settings on supervised student and teen accounts heading into 2027.",
            whyItMatters = "Kids often treat chatbots like search engines or tutors—checking defaults early prevents personal oversharing and homework shortcuts.",
            actionLabel = "Review AI Boundaries & scripts",
            targetGuideId = "guide_habits"
        ),
        NewsDigestItem(
            id = "news_global_age_trends_2026",
            title = "Global age-restriction trends make age-band guides essential",
            dateLabel = "2026 Digest",
            topic = NewsTopic.POLICY,
            regionNote = "International regulatory shift",
            summary = "More regions are proposing stricter age checks, default private teen accounts, and reduced overnight push notifications for minors across video and social apps.",
            whyItMatters = "Platform rules now shift by country and birthdate, so matching your child's real age band and reviewing settings quarterly keeps defaults accurate.",
            actionLabel = "Compare age-band tools",
            targetGuideId = "guide_tiktok"
        ),
        NewsDigestItem(
            id = "news_tiktok_overnight_quiet",
            title = "Evening push-notification muting & Family Pairing insights",
            dateLabel = "Late 2026",
            topic = NewsTopic.SOCIAL_SAFETY,
            regionNote = "Check local app version",
            summary = "Short-form video platforms continue emphasizing Family Pairing activity summaries and automatic overnight push muting (9 PM for 13–15, 10 PM for 16–17).",
            whyItMatters = "Quieting late-night chimes protects sleep far better than relying on willpower alone once the lights go out.",
            actionLabel = "Open TikTok Family Pairing guide",
            targetGuideId = "guide_tiktok",
            externalUrl = GuideCatalog.TIKTOK_FAMILY_PAIRING_URL
        ),
        NewsDigestItem(
            id = "news_browser_dns_habits",
            title = "Mobile browser gaps highlight Private DNS & bookmarks",
            dateLabel = "2026 Digest",
            topic = NewsTopic.PARENTAL_TOOLS,
            regionNote = "Android devices",
            summary = "Because Android Chrome does not run desktop extensions, families increasingly pair Family Link Chrome filters with family-safe Private DNS and pinned homework bookmarks.",
            whyItMatters = "A quick 3-minute DNS setup adds an extra safety net across alternative browsers and cellular networks.",
            actionLabel = "Open Safe Browsing & DNS guide",
            targetGuideId = "guide_browsing",
            externalUrl = GuideCatalog.SAFE_SEARCH_URL
        )
    )

    val dailyTips: List<ParentingTipItem> = listOf(
        ParentingTipItem(
            id = "daily_tip_heads_up",
            category = "Smooth Transitions",
            title = "Give a calm 5-minute heads-up",
            body = "Letting kids finish their current round or sentence turns screen-off time into a respectful handoff instead of a tug-of-war.",
            quickAction = "Try starting a Soraia Focus Timer for the last 10 minutes."
        ),
        ParentingTipItem(
            id = "daily_tip_charging",
            category = "Sleep & Eyes",
            title = "Park screens outside bedrooms overnight",
            body = "A shared kitchen charging spot removes late-night notification temptation for both kids and adults.",
            quickAction = "Aim for 45–60 minutes screen-free before lights out."
        ),
        ParentingTipItem(
            id = "daily_tip_curiosity",
            category = "Connection First",
            title = "Ask to see one favorite clip or game",
            body = "Five minutes of genuine curiosity helps kids come to you quickly when something weird or upsetting pops up online.",
            quickAction = "Save the lecture—just ask what makes it fun."
        ),
        ParentingTipItem(
            id = "daily_tip_app_audit",
            category = "App Hygiene",
            title = "Spot-check one new app together",
            body = "When a child downloads a new app, open its privacy and notification menu together before turning them loose.",
            quickAction = "Log it in Limits > Reviewed Apps."
        ),
        ParentingTipItem(
            id = "daily_tip_ai_tutor",
            category = "AI Habits",
            title = "Use AI to explain steps, not skip them",
            body = "Coach kids to ask \"Can you give me a hint?\" and never paste full names, schools, or private photos into prompts.",
            quickAction = "Read the AI shortcut script in Guides."
        ),
        ParentingTipItem(
            id = "daily_tip_20_20_20",
            category = "Healthy Eyes",
            title = "Practice the 20-20-20 eye break",
            body = "Every 20 minutes on a screen, look at something 20 feet away for 20 seconds to reduce eye strain and headaches.",
            quickAction = "Pair breaks with a quick glass of water."
        ),
        ParentingTipItem(
            id = "daily_tip_no_shame",
            category = "Safety Trust",
            title = "Lower the fear of reporting mistakes",
            body = "Kids hide scam links and awkward DMs when they fear losing their phone immediately. Promise a calm team response first.",
            quickAction = "Say: \"If it feels off, show me—we'll solve it together.\""
        )
    )

    val weeklyTips: List<ParentingTipItem> = listOf(
        ParentingTipItem(
            id = "weekly_tip_review_fl",
            category = "Weekly Check-Up",
            title = "Review one Family Link permission this week",
            body = "Take 2 minutes on Sunday to check newly requested apps, Chrome safe-search filters, and bedtime schedules—small tweaks beat big resets.",
            quickAction = "Update your child's Reviewed Apps log right after."
        ),
        ParentingTipItem(
            id = "weekly_tip_social_dms",
            category = "Social Settings",
            title = "Check DM & group-chat settings once a month",
            body = "App updates sometimes shift message request defaults. Verify only friends or followers can send DMs or add your teen to groups.",
            quickAction = "Use the Social Apps checklists in Guides."
        ),
        ParentingTipItem(
            id = "weekly_tip_spending",
            category = "Spending Guardrails",
            title = "Require parent approval for every purchase",
            body = "Confirm in-app purchase approvals are enabled on Google Play and inside games so gems, skins, or trial subscriptions never surprise you.",
            quickAction = "Complete the Account & 2FA Audit in Guides."
        ),
        ParentingTipItem(
            id = "weekly_tip_family_model",
            category = "Lead by Example",
            title = "Pick one device-free family ritual",
            body = "Meals, car rides, or Saturday morning pancakes without phones teach digital balance better than any rule list ever can.",
            quickAction = "Let your kids pick this week's screen-free activity."
        ),
        ParentingTipItem(
            id = "weekly_tip_scam_quiz",
            category = "Digital Literacy",
            title = "Play \"Spot the Scam\" over dinner",
            body = "Read one realistic fake text or \"free game coins\" pop-up and ask everyone what clues give it away (urgency, weird links, secrecy).",
            quickAction = "Builds pause-before-tapping instincts."
        )
    )

    val conversationScripts: List<ConversationScript> = listOf(
        ConversationScript(
            id = "script_ai_shortcuts",
            scenario = "AI homework shortcuts",
            ageTag = "Tweens & Teens",
            opener = "\"I noticed AI tools can write whole paragraphs fast. How are you using them so you still actually learn the material?\"",
            followUp = "\"Let's try asking it for a hint or a practice question instead—and keep names, school info, and private photos out.\"",
            avoidLine = "Avoid: \"Never touch AI—it's cheating.\""
        ),
        ConversationScript(
            id = "script_dms",
            scenario = "Unwanted DMs or group chats",
            ageTag = "Ages 10–17",
            opener = "\"Has anyone you don't know in real life messaged you or added you to a weird group chat lately?\"",
            followUp = "\"You won't lose your phone for telling me. Let's screenshot it if needed, block/report together, and keep DMs set to Friends.\"",
            avoidLine = "Avoid: \"Give me your phone right now or you're grounded.\""
        ),
        ConversationScript(
            id = "script_spending",
            scenario = "In-app spending & \"free\" coins",
            ageTag = "All Ages",
            opener = "\"Games are designed to make upgrades feel super urgent right when you're having fun. What's catching your eye?\"",
            followUp = "\"Let's wait 48 hours before deciding on any purchase, and keep store approvals on so we check every charge together.\"",
            avoidLine = "Avoid: \"That's a waste of money.\""
        ),
        ConversationScript(
            id = "script_pushback",
            scenario = "Screen-time pushback",
            ageTag = "All Ages",
            opener = "\"I know stopping mid-game feels frustrating—you were right in the middle of something fun.\"",
            followUp = "\"When the Soraia chime hits, finish this checkpoint or save, park the device, and let's grab a quick reset together.\"",
            avoidLine = "Avoid: \"Because I said so—hand it over!\""
        )
    )

    val readinessMilestones: List<ReadinessMilestone> = listOf(
        ReadinessMilestone(
            ageBand = "Younger Kids (3–9)",
            stageTitle = "Co-pilot & curated spaces",
            skills = listOf(
                "Uses Kid-specific apps (YouTube Kids, Kids Space, PBS KIDS) instead of open feeds",
                "Asks a parent before downloading anything or tapping unfamiliar pop-ups",
                "Stops calmly when a timer chimes or episode ends"
            ),
            parentFocus = "Shared living-room screens, approved sites only, and predictable timers."
        ),
        ReadinessMilestone(
            ageBand = "Tweens (10–12)",
            stageTitle = "Guided independence",
            skills = listOf(
                "Knows never to share school, address, passwords, or private photos online",
                "Pauses and checks with an adult before trusting urgent links or \"free\" rewards",
                "Charges devices outside the bedroom and keeps homework tabs focused"
            ),
            parentFocus = "Google Family Link approvals, SafeSearch/DNS filtering, and weekly check-ins."
        ),
        ReadinessMilestone(
            ageBand = "Teens (13–17)",
            stageTitle = "Trust with transparent guardrails",
            skills = listOf(
                "Understands private-by-default accounts, Hidden Words, and blocking/reporting",
                "Uses AI tools as study tutors without sharing personal data",
                "Helps negotiate realistic Sleep Mode and school-night schedules"
            ),
            parentFocus = "Family Pairing / Meta Supervision, regular check-ins, and mutual digital respect."
        )
    )

    val securityAuditSteps: List<SecurityAuditStep> = listOf(
        SecurityAuditStep(
            stepKey = "audit_2fa_parent",
            title = "Turn on 2-Step Verification on your parent Google account",
            detail = "Protects Family Link approvals, purchases, and your Soraia family profile from takeovers."
        ),
        SecurityAuditStep(
            stepKey = "audit_2fa_child",
            title = "Enable 2FA on teen email & social accounts",
            detail = "Use an authenticator app or passkey where supported instead of weak reused passwords."
        ),
        SecurityAuditStep(
            stepKey = "audit_purchase_approval",
            title = "Require approval for all Google Play purchases",
            detail = "Prevents accidental subscriptions, gems, or in-app charges without your password or prompt."
        ),
        SecurityAuditStep(
            stepKey = "audit_unique_passwords",
            title = "Replace shared or obvious passwords",
            detail = "Never reuse the child's birthday, pet name, or school mascot across gaming and email accounts."
        ),
        SecurityAuditStep(
            stepKey = "audit_location_sharing",
            title = "Review photo & app location permissions",
            detail = "Set apps to 'Only while using' or 'Don't allow' unless family safety sharing requires it."
        )
    )

    val weeklyCheckInPrompts: List<String> = listOf(
        "What was the funniest or most useful thing you saw online this week?",
        "Did any app, ad, or message feel pushy, weird, or uncomfortable?",
        "Do our current school-night limits feel fair—or should we tweak one together?",
        "What's one offline thing you'd love to do together this weekend?"
    )

    fun dailyTipForToday(): ParentingTipItem {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return dailyTips[(dayOfYear - 1).mod(dailyTips.size)]
    }

    fun initialWeeklyTipIndex(): Int {
        val weekOfYear = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)
        return (weekOfYear - 1).mod(weeklyTips.size)
    }
}
