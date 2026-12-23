package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class GuideTopic(val label: String) {
    ALL("All"),
    FAMILY_LINK("Family Link"),
    SOCIAL_APPS("Social Apps"),
    KID_APPS("Kids Apps"),
    BROWSING("Browsing & DNS"),
    SAFETY("Safety Tips"),
    HABITS("Habits")
}

enum class AppAgeBand(val label: String) {
    ALL("All Ages"),
    YOUNGER("Younger Kids"),
    TWEENS("Tweens"),
    TEENS("Teens")
}

enum class KidToolKind(val label: String) {
    APP("Kid App"),
    BROWSER("Browser"),
    AI_LEARNING("AI / Learning")
}

data class GuideStep(
    val stepKey: String,
    val title: String,
    val detail: String,
    val actionLabel: String? = null,
    val actionUrl: String? = null
)

data class KidAppRecommendation(
    val name: String,
    val kind: KidToolKind,
    val ageBand: AppAgeBand,
    val ageBadge: String,
    val replaces: String,
    val whyItHelps: String,
    val supervisionNote: String,
    val playStoreUrl: String
)

data class BrowserExtraTip(
    val title: String,
    val summary: String,
    val caveat: String
)

data class SafetyTipCard(
    val id: String,
    val category: String,
    val title: String,
    val bullets: List<String>,
    val parentLine: String
)

data class ParentGuide(
    val id: String,
    val title: String,
    val subtitle: String,
    val topic: GuideTopic,
    val readMinutes: Int,
    val ageRange: String,
    @DrawableRes val imageRes: Int,
    val summary: String,
    val steps: List<GuideStep>,
    val proTip: String,
    val noteBanner: String? = null,
    val isSocialSetup: Boolean = false
)

object GuideCatalog {

    const val FAMILY_LINK_URL =
        "https://play.google.com/store/apps/details?id=com.google.android.apps.kids.familylink"
    const val SAFE_SEARCH_URL = "https://www.google.com/safesearch"
    const val TIKTOK_FAMILY_PAIRING_URL = "https://www.tiktok.com/safety/en/guardians-guide/"
    const val INSTAGRAM_SUPERVISION_URL = "https://familycenter.instagram.com/"
    const val META_FAMILY_CENTER_URL = "https://familycenter.meta.com/"

    val offlineBreakSuggestions = listOf(
        "Grab a glass of water together and stretch for two minutes.",
        "Take a quick walk outside or look out a window at something far away.",
        "Sketch a favorite scene from what they were just watching or playing.",
        "Ask them to teach you one cool thing they learned today.",
        "Set a 10-minute board game, card round, or LEGO mini-challenge.",
        "Help prep a quick snack together before starting the next activity."
    )

    val kidApps: List<KidAppRecommendation> = listOf(
        // Younger Kids
        KidAppRecommendation(
            name = "YouTube Kids",
            kind = KidToolKind.APP,
            ageBand = AppAgeBand.YOUNGER,
            ageBadge = "Ages 4–9",
            replaces = "Standard YouTube",
            whyItHelps = "Approved Content Only mode lets you hand-pick channels and set a built-in timer.",
            supervisionNote = "Turn off search for ages under 8 and review watch history weekly.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.google.android.apps.youtube.kids"
        ),
        KidAppRecommendation(
            name = "Google Kids Space",
            kind = KidToolKind.APP,
            ageBand = AppAgeBand.YOUNGER,
            ageBadge = "Ages 3–9",
            replaces = "Open tablet home screen",
            whyItHelps = "Teacher-approved books, videos, and play apps without open browser clutter.",
            supervisionNote = "Pair with Family Link to cap daily tablet minutes.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.google.android.apps.kids.home"
        ),
        KidAppRecommendation(
            name = "Khan Academy Kids",
            kind = KidToolKind.AI_LEARNING,
            ageBand = AppAgeBand.YOUNGER,
            ageBadge = "Ages 2–8",
            replaces = "Ad-heavy game apps",
            whyItHelps = "100% free reading, math, and emotional-learning paths with no ads or purchases.",
            supervisionNote = "Great choice for guilt-free 'Learning' category time.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=org.khankids.android"
        ),
        KidAppRecommendation(
            name = "PBS KIDS Video",
            kind = KidToolKind.APP,
            ageBand = AppAgeBand.YOUNGER,
            ageBadge = "Ages 3–8",
            replaces = "Algorithmic streaming",
            whyItHelps = "Development-focused shows with calm pacing and zero surprise pop-ups.",
            supervisionNote = "Use episodes as natural stopping points instead of timers mid-video.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=org.pbskids.video"
        ),
        KidAppRecommendation(
            name = "Kiddle (via Chrome)",
            kind = KidToolKind.BROWSER,
            ageBand = AppAgeBand.YOUNGER,
            ageBadge = "Ages 5–10",
            replaces = "Open web search",
            whyItHelps = "Visual kid-oriented search results filtered for school projects and curiosity.",
            supervisionNote = "Bookmark Kiddle in Chrome and set Family Link to approved sites only.",
            playStoreUrl = "https://www.kiddle.co/"
        ),
        // Tweens
        KidAppRecommendation(
            name = "Duolingo",
            kind = KidToolKind.AI_LEARNING,
            ageBand = AppAgeBand.TWEENS,
            ageBadge = "Ages 8–13",
            replaces = "Passive scrolling",
            whyItHelps = "Short bite-sized language practice with clear streaks and gentle reminders.",
            supervisionNote = "Set profile privacy to private for younger tweens so leaderboards stay quiet.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.duolingo"
        ),
        KidAppRecommendation(
            name = "Brave Browser",
            kind = KidToolKind.BROWSER,
            ageBand = AppAgeBand.TWEENS,
            ageBadge = "Ages 10–13",
            replaces = "Ad-cluttered browsers",
            whyItHelps = "Built-in ad and tracker blocking on Android where Chrome extensions aren't available.",
            supervisionNote = "Note: Google Family Link web filters apply specifically to Chrome; use Private DNS for other browsers.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.brave.browser"
        ),
        KidAppRecommendation(
            name = "Google Read Along",
            kind = KidToolKind.AI_LEARNING,
            ageBand = AppAgeBand.TWEENS,
            ageBadge = "Ages 6–11",
            replaces = "Unstructured browsing",
            whyItHelps = "On-device reading buddy listens and gently coaches pronunciation without public chat.",
            supervisionNote = "Works offline too—handy for car rides and wind-down time.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.google.android.apps.seekh"
        ),
        KidAppRecommendation(
            name = "Firefox for Android",
            kind = KidToolKind.BROWSER,
            ageBand = AppAgeBand.TWEENS,
            ageBadge = "Ages 10–15",
            replaces = "Default mobile browser",
            whyItHelps = "One of the few Android browsers supporting curated add-ons like uBlock Origin.",
            supervisionNote = "Pair with Family-Safe Private DNS because Family Link site allowlists apply to Chrome only.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=org.mozilla.firefox"
        ),
        // Teens
        KidAppRecommendation(
            name = "Khan Academy & Study Tools",
            kind = KidToolKind.AI_LEARNING,
            ageBand = AppAgeBand.TEENS,
            ageBadge = "Ages 13–17",
            replaces = "Unchecked answer bots",
            whyItHelps = "Structured hints and step-by-step mastery instead of just handing over homework answers.",
            supervisionNote = "Agree that AI tools explain steps—never paste full names, schools, or private photos.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=org.khanacademy.android"
        ),
        KidAppRecommendation(
            name = "DuckDuckGo Browser",
            kind = KidToolKind.BROWSER,
            ageBand = AppAgeBand.TEENS,
            ageBadge = "Ages 13–17",
            replaces = "Heavy ad tracking",
            whyItHelps = "Blocks hidden trackers, strips invasive ads, and teaches privacy habits with one tap.",
            supervisionNote = "Set Safe Search to Strict together and talk through why private search matters.",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.duckduckgo.mobile.android"
        )
    )

    val browserExtras: List<BrowserExtraTip> = listOf(
        BrowserExtraTip(
            title = "SafeSearch Enforcement",
            summary = "Lock SafeSearch to 'Filter' inside Google Family Link > Controls > Google Search and inside Chrome profiles.",
            caveat = "On non-Chrome Android browsers, enforce SafeSearch at the DNS level using family.adguard-dns.com or NextDNS."
        ),
        BrowserExtraTip(
            title = "Ad & Tracker Reduction",
            summary = "Reduce impulsive clicks and creepy behavioral ads using built-in shields (Brave, DuckDuckGo) or Firefox + uBlock Origin.",
            caveat = "Android Chrome does not support desktop extensions. Keep Chrome when you rely on Family Link's strict site allowlists."
        ),
        BrowserExtraTip(
            title = "Kid-Friendly Bookmarks",
            summary = "Pin 5–8 trusted homework, science, library, and hobby sites directly on the home screen so kids don't hunt through search results.",
            caveat = "Bookmarks cut accidental misclicks, especially for early readers."
        ),
        BrowserExtraTip(
            title = "Honest Android Browser & DNS Caveats",
            summary = "Private DNS filters known adult domains across Wi-Fi and cellular networks without slowing down the phone.",
            caveat = "Teens can disable Private DNS in Settings unless locked via Family Link or talked through openly as a family agreement."
        )
    )

    val safetyTips: List<SafetyTipCard> = listOf(
        SafetyTipCard(
            id = "tip_privacy",
            category = "Privacy Basics",
            title = "Keep Real-Life Details Off Public Feeds",
            bullets = listOf(
                "Never share school names, jersey numbers, home addresses, or live vacation locations.",
                "Review location sharing in photos and social apps every few months."
            ),
            parentLine = "Try: 'If we wouldn't put this photo on a poster in town, let's send it only to family.'"
        ),
        SafetyTipCard(
            id = "tip_ai",
            category = "AI Boundaries",
            title = "Healthy AI Prompt Habits",
            bullets = listOf(
                "Remind kids that AI bots can sound confident while getting facts wrong—always double-check.",
                "Never type personal secrets, phone numbers, health notes, or classmates' names into prompts."
            ),
            parentLine = "Try: 'Use AI like a tutor that explains the next step, not a shortcut that writes for you.'"
        ),
        SafetyTipCard(
            id = "tip_scams",
            category = "Link & Scam Checks",
            title = "Pause Before Tapping",
            bullets = listOf(
                "Watch for 'free Robux/gems', urgent account warnings, or strangers asking to move chat apps.",
                "Check sender domains together before entering any password or code."
            ),
            parentLine = "Try: 'If a message feels rushed or too good to be true, screenshot it and check with me first.'"
        ),
        SafetyTipCard(
            id = "tip_breaks",
            category = "Screen-Break Habits",
            title = "Protect Sleep & Eyes",
            bullets = listOf(
                "Use the 20-20-20 rule: every 20 minutes, look 20 feet away for 20 seconds.",
                "Park phones on a kitchen charger 45–60 minutes before bedtime."
            ),
            parentLine = "Try: 'Let's wrap up this round together when the Soraia chime goes off.'"
        )
    )

    // Order places Common Social & Video Apps directly after Google Family Link!
    val guides: List<ParentGuide> = listOf(
        ParentGuide(
            id = "guide_family_link",
            title = "Google Family Link Setup",
            subtitle = "OS-level daily limits, app approvals, and bedtime locks",
            topic = GuideTopic.FAMILY_LINK,
            readMinutes = 6,
            ageRange = "Ages 6–15",
            imageRes = R.drawable.img_guide_familylink,
            summary = "Soraia acts as your calm habit timer, alert hub, and setup co-pilot. Pair it with Google Family Link for hard OS-level app locks on your child's Android device.",
            steps = listOf(
                GuideStep(
                    stepKey = "fl_install_parent_app",
                    title = "Install Google Family Link",
                    detail = "Download Family Link on your phone and sign in with your adult Google account to manage your family group.",
                    actionLabel = "Open Family Link",
                    actionUrl = FAMILY_LINK_URL
                ),
                GuideStep(
                    stepKey = "fl_link_child_account",
                    title = "Link your child's Google account",
                    detail = "Enter your child's real birthdate so Google applies age-appropriate privacy defaults automatically."
                ),
                GuideStep(
                    stepKey = "fl_daily_limit",
                    title = "Set daily device & app limits",
                    detail = "In Family Link > Screen time > Time limits, set a realistic weekday cap and tighter limits for high-pull apps."
                ),
                GuideStep(
                    stepKey = "fl_downtime",
                    title = "Schedule bedtime & school downtime",
                    detail = "Lock entertainment apps 60 minutes before sleep and during class hours—calls to parents stay available."
                ),
                GuideStep(
                    stepKey = "fl_play_approvals",
                    title = "Require Play Store download approvals",
                    detail = "In Content restrictions > Google Play, set approvals to 'All content' so every install asks you first."
                )
            ),
            proTip = "Give kids a warm 5–10 minute heads-up before hard locks trigger so stopping feels respectful instead of sudden."
        ),
        // Post-Family Link Section: Common Social & Video Apps
        ParentGuide(
            id = "guide_tiktok",
            title = "TikTok Family Pairing",
            subtitle = "Preset teen protections, daily caps, and overnight muting",
            topic = GuideTopic.SOCIAL_APPS,
            readMinutes = 4,
            ageRange = "Teens 13–17",
            imageRes = R.drawable.img_guide_apps,
            noteBanner = "No official kids version exists for TikTok. Feature availability varies by region—check your app's Family Pairing menu.",
            isSocialSetup = true,
            summary = "Link parent and teen accounts through TikTok Family Pairing to keep accounts private, review activity insights, and protect sleep schedules.",
            steps = listOf(
                GuideStep(
                    stepKey = "tiktok_family_pairing",
                    title = "Link accounts via Family Pairing",
                    detail = "Open Profile > Menu > Settings and privacy > Family Pairing to connect your phone and unlock expanded activity insights.",
                    actionLabel = "TikTok Guardian Guide",
                    actionUrl = TIKTOK_FAMILY_PAIRING_URL
                ),
                GuideStep(
                    stepKey = "tiktok_private_defaults",
                    title = "Verify private defaults & content rules",
                    detail = "Confirm the teen account is set to Private, Restrict Mode is active, and age-appropriate content rules match their age."
                ),
                GuideStep(
                    stepKey = "tiktok_daily_limit",
                    title = "Confirm 60-min default daily limit",
                    detail = "Review the daily screen-time cap (60 minutes by default for teens) and set a passcode only you know."
                ),
                GuideStep(
                    stepKey = "tiktok_push_mute",
                    title = "Check overnight notification muting",
                    detail = "Verify push notifications mute overnight—9:00 PM for ages 13–15, and 10:00 PM for ages 16–17."
                ),
                GuideStep(
                    stepKey = "tiktok_dm_comments",
                    title = "Limit direct messages & comments",
                    detail = "Restrict DMs to Friends (or Off for younger teens) and set comments and Duet/Stitch to Friends only."
                )
            ),
            proTip = "Ask your teen to show you 3 videos from their For You feed once a week—curiosity builds trust faster than silent checking."
        ),
        ParentGuide(
            id = "guide_instagram",
            title = "Instagram Teen Accounts",
            subtitle = "Private defaults, supervision, Sleep Mode, and DM controls",
            topic = GuideTopic.SOCIAL_APPS,
            readMinutes = 5,
            ageRange = "Teens 13–17",
            imageRes = R.drawable.img_guide_apps,
            noteBanner = "No official kids version exists for Instagram. Teen Accounts rollout varies by region; confirm each toggle in Family Center.",
            isSocialSetup = true,
            summary = "Use Instagram Teen Accounts and Meta Family Center supervision to enforce private-by-default rules, quiet DMs, and review weekly activity.",
            steps = listOf(
                GuideStep(
                    stepKey = "ig_supervision_link",
                    title = "Connect Meta Family Center supervision",
                    detail = "Link parent and teen accounts so changes to stricter privacy protections require parent approval (mandatory under 16).",
                    actionLabel = "Instagram Family Center",
                    actionUrl = INSTAGRAM_SUPERVISION_URL
                ),
                GuideStep(
                    stepKey = "ig_private_default",
                    title = "Confirm private-by-default & sensitive filters",
                    detail = "Keep under-18 accounts Private and confirm sensitive content controls stay on 'Less' to limit harsh recommendations."
                ),
                GuideStep(
                    stepKey = "ig_dm_hidden_words",
                    title = "Configure DM/group controls & Hidden Words",
                    detail = "Limit who can message or add your teen to group chats to people they follow, and enable Hidden Words filtering."
                ),
                GuideStep(
                    stepKey = "ig_visibility_check",
                    title = "Review followers, blocks & 7-day AI topics",
                    detail = "Use supervision insights to see recent follows/blocked accounts and review 7-day Meta AI topic visibility where available."
                ),
                GuideStep(
                    stepKey = "ig_sleep_limits",
                    title = "Enable Sleep Mode & daily reminders",
                    detail = "Turn on Sleep Mode overnight to mute notifications and auto-reply to DMs, plus a daily time limit reminder."
                )
            ),
            proTip = "Remind teens that 'Report' and 'Block' aren't dramatic—they're healthy everyday tools to keep a feed peaceful."
        ),
        ParentGuide(
            id = "guide_facebook",
            title = "Facebook & Messenger Teens",
            subtitle = "Teen supervision, 60-min reminders, and 10 PM–7 AM Sleep Mode",
            topic = GuideTopic.SOCIAL_APPS,
            readMinutes = 4,
            ageRange = "Teens 13–17",
            imageRes = R.drawable.img_guide_familylink,
            noteBanner = "No official kids version of Facebook exists. (Messenger Kids is separate for ages under 13 in select regions.) Teen supervision features roll out regionally.",
            isSocialSetup = true,
            summary = "Set up Meta Family Center for Facebook & Messenger to protect teen privacy, guard against nudity or unwanted contact, and encourage healthy pauses.",
            steps = listOf(
                GuideStep(
                    stepKey = "fb_supervision",
                    title = "Enable Teen Accounts supervision",
                    detail = "Link in Meta Family Center so parent approval is required before loosening privacy or safety settings.",
                    actionLabel = "Meta Family Center",
                    actionUrl = META_FAMILY_CENTER_URL
                ),
                GuideStep(
                    stepKey = "fb_reminders_sleep",
                    title = "Set 60-min reminders & 10 PM–7 AM Sleep Mode",
                    detail = "Confirm daily break reminders fire at 60 minutes and Sleep Mode silences alerts between 10:00 PM and 7:00 AM."
                ),
                GuideStep(
                    stepKey = "fb_friends_contacts",
                    title = "Review friends & Messenger contacts visibility",
                    detail = "Restrict friend requests and message requests to Friends of Friends or existing contacts only."
                ),
                GuideStep(
                    stepKey = "fb_nudity_location",
                    title = "Check nudity protection & location notices",
                    detail = "Confirm on-device nudity protection warnings stay on in chats and turn off precise live location sharing notices."
                )
            ),
            proTip = "For kids under 13 who want to chat with grandparents, stick to Messenger Kids (region-dependent) or family-approved video calling instead of Facebook."
        ),
        ParentGuide(
            id = "guide_browsing",
            title = "Safe Browsing & DNS Limits",
            subtitle = "SafeSearch, approved sites, and mobile browser caveats",
            topic = GuideTopic.BROWSING,
            readMinutes = 4,
            ageRange = "Ages 5–17",
            imageRes = R.drawable.img_guide_browsing,
            summary = "Layer quiet, reliable browsing guardrails so curious searches stay age-appropriate across Wi-Fi and cellular networks.",
            steps = listOf(
                GuideStep(
                    stepKey = "browsing_safesearch",
                    title = "Lock Google SafeSearch to Filter",
                    detail = "Turn on SafeSearch inside Family Link > Google Search so explicit images and results stay filtered automatically.",
                    actionLabel = "Open SafeSearch",
                    actionUrl = SAFE_SEARCH_URL
                ),
                GuideStep(
                    stepKey = "browsing_chrome_filter",
                    title = "Restrict Chrome websites",
                    detail = "Choose 'Only allow approved websites' for younger kids or 'Try to block explicit sites' for tweens and teens."
                ),
                GuideStep(
                    stepKey = "browsing_private_dns",
                    title = "Enable Family-Safe Private DNS",
                    detail = "In Android Settings > Network & internet > Private DNS, enter 'family.adguard-dns.com' for system-wide domain filtering."
                ),
                GuideStep(
                    stepKey = "browsing_bookmarks",
                    title = "Pin trusted bookmarks to the home screen",
                    detail = "Add library, homework, and kid-safe search shortcuts so kids don't rely on open web searches."
                )
            ),
            proTip = "Technical filters catch honest mistakes; keeping screens in shared living rooms keeps conversations easy."
        ),
        ParentGuide(
            id = "guide_habits",
            title = "Calm Screen-Time Routines",
            subtitle = "Family agreements, bedroom boundaries, and warm transitions",
            topic = GuideTopic.HABITS,
            readMinutes = 4,
            ageRange = "All Ages",
            imageRes = R.drawable.img_guide_browsing,
            summary = "Pair technical settings with warm, predictable daily habits so kids build self-control over time.",
            steps = listOf(
                GuideStep(
                    stepKey = "habits_charging_station",
                    title = "Keep a kitchen charging station",
                    detail = "Charge phones and tablets outside bedrooms overnight for better sleep and fewer late-night pings."
                ),
                GuideStep(
                    stepKey = "habits_co_viewing",
                    title = "Check in with curiosity once a week",
                    detail = "Ask your child to walk you through a favorite game or creator without lecturing."
                ),
                GuideStep(
                    stepKey = "habits_pause_script",
                    title = "Agree on a calm pause script",
                    detail = "Decide together how a Soraia chime works: finish the sentence/round, save progress, and switch offline."
                )
            ),
            proTip = "Consistency beats strictness—calm, predictable pauses work far better than surprise confiscations."
        )
    )

    val socialGuides: List<ParentGuide> get() = guides.filter { it.isSocialSetup }

    fun isStepCompleted(
        checklists: Map<String, Boolean>,
        childId: String,
        rawStepKey: String
    ): Boolean {
        val scopedKey = checklistDocKey(childId, rawStepKey)
        return checklists[scopedKey] == true || (childId == "all" && checklists[rawStepKey] == true)
    }

    fun guideCompletion(
        guide: ParentGuide,
        checklists: Map<String, Boolean>,
        childId: String
    ): Pair<Int, Int> {
        val done = guide.steps.count { isStepCompleted(checklists, childId, it.stepKey) }
        return done to guide.steps.size
    }

    fun totalCompletion(
        checklists: Map<String, Boolean>,
        childId: String
    ): Pair<Int, Int> {
        val all = guides.flatMap { it.steps }
        val done = all.count { isStepCompleted(checklists, childId, it.stepKey) }
        return done to all.size
    }

    fun nextUnfinishedGuide(
        checklists: Map<String, Boolean>,
        childId: String
    ): ParentGuide =
        guides.firstOrNull { g -> g.steps.any { !isStepCompleted(checklists, childId, it.stepKey) } }
            ?: guides.first()
}
