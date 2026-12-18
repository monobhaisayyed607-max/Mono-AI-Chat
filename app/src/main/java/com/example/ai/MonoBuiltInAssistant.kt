package com.example.ai

import com.example.data.VoiceLanguage
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object MonoBuiltInAssistant {

    private enum class ReplyLang {
        HINDI,
        HINGLISH,
        ENGLISH,
    }

    private val HINGLISH_MARKERS = setOf(
        "kya", "kaise", "kaisa", "kaisi", "hai", "hain", "hoon", "ho", "haan", "nahi", "nhi",
        "bhai", "yaar", "dost", "aap", "tum", "mera", "meri", "mere", "tera", "batao", "bata",
        "samjhao", "samjha", "karo", "karna", "chahiye", "shukriya", "theek", "accha", "acha",
        "kaun", "kahan", "kab", "kyu", "kyun", "kitna", "likho", "banao", "madad", "mein", "me",
        "aur", "par", "se", "ko", "ka", "ki", "ke", "wala", "wali", "salam", "assalamualaikum",
        "walaikum", "namaste", "bohot", "bahut", "thoda", "jaldi", "aaj", "kal", "abhi",
    )

    suspend fun streamReply(
        history: List<ConversationTurn>,
        userMessage: String,
        preferredLanguage: VoiceLanguage,
        attachedImage: android.graphics.Bitmap? = null,
        attachedDocument: AttachedDocument? = null,
        extraContextInstructions: String = "",
        onDelta: suspend (String) -> Unit,
    ) {
        val responseText = buildReply(
            history = history,
            userMessage = userMessage,
            preferredLanguage = preferredLanguage,
            attachedImage = attachedImage,
            attachedDocument = attachedDocument,
            extraContextInstructions = extraContextInstructions,
        )
        streamWords(responseText, onDelta)
    }

    internal fun buildReply(
        history: List<ConversationTurn>,
        userMessage: String,
        preferredLanguage: VoiceLanguage,
        attachedImage: android.graphics.Bitmap? = null,
        attachedDocument: AttachedDocument? = null,
        extraContextInstructions: String = "",
    ): String {
        val trimmed = userMessage.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val lang = detectReplyLanguage(trimmed, preferredLanguage, extraContextInstructions)
        val isFirstAssistantTurn = history.none { !it.isUser }
        val isTaskMode = extraContextInstructions.contains("TASK EXECUTION", ignoreCase = true)

        // 1. Attachment-aware handling
        if (attachedImage != null || attachedDocument != null) {
            return buildAttachmentReply(
                lower = lower,
                lang = lang,
                attachedImage = attachedImage,
                attachedDocument = attachedDocument,
            )
        }

        // 2. Follow-up modifiers ("aur batao", "more", "explain more", "short")
        if (isFollowUpRequest(lower) && history.isNotEmpty()) {
            val lastUser = history.lastOrNull { it.isUser }?.text.orEmpty()
            return buildFollowUpReply(lastUser, lang)
        }

        // 3. Developer, Creator, Identity, Version, Mono Mobile Repair
        if (mentionsMonoMobileRepair(lower)) {
            return buildMonoRepairReply(lang)
        }
        if (isCallingMonoCasually(lower)) {
            return buildCasualMonoGreetingReply(lang)
        }
        if (asksAboutIdentityOrDeveloper(lower)) {
            return buildIdentityReply(lang)
        }

        // 4. Greetings (Assalamualaikum, Salam, Namaste, Hello, Hi, How are you)
        if (isGreetingOrHowAreYou(lower)) {
            return buildGreetingReply(lower, lang, isFirstAssistantTurn)
        }

        // 5. Thanks / Farewells
        if (isThanksOrFarewell(lower)) {
            return buildCourtesyReply(lower, lang)
        }

        // 6. Capabilities / Help
        if (asksWhatCanYouDo(lower)) {
            return buildCapabilitiesReply(lang)
        }

        // 7. Quick Math expression
        evaluateSimpleMath(trimmed)?.let { mathResult ->
            return buildMathReply(trimmed, mathResult, lang)
        }

        // 8. Time & Date queries
        if (asksTimeOrDate(lower)) {
            return buildTimeDateReply(lower, lang)
        }

        // 9. Specific popular / starter / helpful topics
        if (containsAny(lower, listOf("quantum", "physics", "black hole", "space", "gravity", "science"))) {
            return buildQuantumOrScienceReply(lower, lang)
        }
        if (containsAny(lower, listOf("plan my day", "schedule", "routine", "productivity", "time table", "timetable"))) {
            return buildDailyPlanReply(lang)
        }
        if (containsAny(lower, listOf("email", "letter", "leave", "application", "message draft", "caption", "bio"))) {
            return buildDraftReply(trimmed, lang)
        }
        if (containsAny(lower, listOf("kotlin", "android", "compose", "python", "java", "html", "code", "programming", "bug", "error"))) {
            return buildCodingReply(lower, lang)
        }
        if (containsAny(lower, listOf("mobile", "phone", "battery", "hanging", "hang", "slow", "storage", "charging", "repair", "network", "wifi"))) {
            return buildMobileTipReply(lower, lang)
        }
        if (containsAny(lower, listOf("joke", "hasao", "funny", "shayari", "quote", "motivat"))) {
            return buildFunOrMotivationReply(lower, lang)
        }

        // 10. Task-mode structured fallback or friendly general conversational reply
        if (isTaskMode) {
            return buildTaskBreakdownReply(trimmed, lang)
        }

        return buildGeneralConversationalReply(
            trimmed = trimmed,
            lang = lang,
            includeWarmSalam = isFirstAssistantTurn,
        )
    }

    private fun detectReplyLanguage(
        text: String,
        preferredLanguage: VoiceLanguage,
        extraContextInstructions: String,
    ): ReplyLang {
        if (text.any { it in '\u0900'..'\u097F' }) {
            return ReplyLang.HINDI
        }
        if (extraContextInstructions.contains("Auto-Translate ON", ignoreCase = true)) {
            return when (preferredLanguage) {
                VoiceLanguage.HINDI -> ReplyLang.HINDI
                VoiceLanguage.HINGLISH -> ReplyLang.HINGLISH
                VoiceLanguage.ENGLISH -> ReplyLang.ENGLISH
            }
        }
        val words = text.lowercase(Locale.ROOT)
            .split(Regex("[^a-zA-Z]+"))
            .filter { it.isNotBlank() }
        val hinglishHits = words.count { it in HINGLISH_MARKERS }
        if (hinglishHits >= 2 || (words.size <= 4 && hinglishHits >= 1 && preferredLanguage != VoiceLanguage.ENGLISH)) {
            return ReplyLang.HINGLISH
        }
        return when (preferredLanguage) {
            VoiceLanguage.HINDI -> if (hinglishHits >= 1) ReplyLang.HINGLISH else ReplyLang.HINDI
            VoiceLanguage.HINGLISH -> ReplyLang.HINGLISH
            VoiceLanguage.ENGLISH -> ReplyLang.ENGLISH
        }
    }

    private fun buildGreetingReply(lower: String, lang: ReplyLang, isFirstTurn: Boolean): String {
        val isUserSalam = "salam" in lower || "salam" in lower.replace(" ", "")
        val greetingPrefix = if (isUserSalam) {
            when (lang) {
                ReplyLang.HINDI -> "वालेकुम अस्सलाम! 😊"
                else -> "Walaikum Assalam!"
            }
        } else {
            when (lang) {
                ReplyLang.HINDI -> "अस्सलामुअलैकुम!"
                else -> "Assalamualaikum!"
            }
        }

        val asksHow = containsAny(lower, listOf("kaise", "how are", "haal", "kya haal", "kaisa"))
        return when (lang) {
            ReplyLang.HINDI -> buildString {
                append("$greetingPrefix ")
                if (asksHow) {
                    appendLine("मैं बिल्कुल ठीक हूँ, अल्हम्दुलिल्लाह! पूछने के लिए शुक्रिया। आप कैसे हैं?")
                } else if (isFirstTurn) {
                    appendLine("कैसे हो आप? मैं **Mono AI Chat** हूँ, Developer Mono Sayyed का बनाया हुआ आपका फ्रेंडली AI असिस्टेंट।")
                } else {
                    appendLine("कैसे हो आप? बताइए, आज मैं आपकी क्या मदद कर सकता हूँ?")
                }
                appendLine()
                appendLine("- आप मुझसे **हिंदी, Hinglish या English** में कुछ भी पूछ सकते हैं")
                append("- पढ़ाई, कोडिंग, डेली प्लानिंग, मोबाइल टिप्स या ड्राफ्टिंग में मदद ले सकते हैं")
            }.trim()

            ReplyLang.HINGLISH -> buildString {
                append("$greetingPrefix ")
                if (asksHow) {
                    appendLine("Main bilkul theek hoon, Alhamdulillah! Poochne ke liye shukriya. Aap kaise hain?")
                } else if (isFirstTurn) {
                    appendLine("Kaise ho aap? Main **Mono AI Chat** hoon, Developer Mono Sayyed ka banaya hua aapka friendly AI assistant.")
                } else {
                    appendLine("Kaise ho? Bataiye, aaj main aapki kya madad kar sakta hoon?")
                }
                appendLine()
                appendLine("- Aap mujhse **Hinglish, Hindi, ya English** mein aaram se baat kar sakte hain")
                append("- Daily planning, writing, coding, ya mobile tips ke liye bas apna sawal likh dijiye")
            }.trim()

            ReplyLang.ENGLISH -> buildString {
                append("$greetingPrefix ")
                if (asksHow) {
                    appendLine("I'm doing great, thank you for asking! How is your day going?")
                } else if (isFirstTurn) {
                    appendLine("How are you doing? I'm **Mono AI Chat**, your friendly assistant crafted by Developer Mono Sayyed.")
                } else {
                    appendLine("How can I help you today?")
                }
                appendLine()
                appendLine("- Chat naturally with me in **English, Hinglish, or Hindi**")
                append("- Ask for study help, drafts, coding examples, daily plans, or quick answers")
            }.trim()
        }
    }

    private fun buildCasualMonoGreetingReply(lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI ->
                "अस्सलामुअलैकुम! हाँ भाई, कैसे हो आप? 😊 मैं **Mono AI Chat** हूँ — बताइए आज मैं आपकी क्या मदद कर सकता हूँ?"
            ReplyLang.HINGLISH ->
                "Assalamualaikum! Haan bhai, kaise ho aap? 😊 Main **Mono AI Chat** hoon — bataiye aaj main aapki kya madad kar sakta hoon?"
            ReplyLang.ENGLISH ->
                "Assalamualaikum! Hey there, how are you doing? 😊 I'm **Mono AI Chat** — tell me how I can help you today!"
        }
    }

    private fun buildCourtesyReply(lower: String, lang: ReplyLang): String {
        val isBye = containsAny(lower, listOf("bye", "allah hafiz", "khuda hafiz", "alvida", "good night", "gn"))
        return when (lang) {
            ReplyLang.HINDI -> if (isBye) {
                "अल्लाह हाफ़िज़! अपना ख्याल रखिएगा। जब भी मदद की ज़रूरत हो, Mono AI Chat हमेशा हाज़िर है।"
            } else {
                "आपका बहुत-बहुत शुक्रिया! 😊 कोई और सवाल हो या किसी चीज़ में मदद चाहिए तो बेझिझक पूछिए।"
            }
            ReplyLang.HINGLISH -> if (isBye) {
                "Allah Hafiz! Apna khayal rakhiyega. Jab bhi zaroorat ho, Mono AI Chat yahin hai!"
            } else {
                "Aapka bahut shukriya! Koi aur sawal ho ya kisi topic par madad chahiye ho toh zaroor bataiye."
            }
            ReplyLang.ENGLISH -> if (isBye) {
                "Allah Hafiz! Take care, and feel free to reach out anytime you need a hand."
            } else {
                "You're very welcome! Let me know anytime if there's anything else I can help you with."
            }
        }
    }

    private fun buildIdentityReply(lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> """
                अस्सलामुअलैकुम! मैं **Mono AI Chat (v1.0.0.0)** हूँ — आपका फ्रेंडली और मददगार AI असिस्टेंट।

                ### मेरे बारे में खास बातें
                - **निर्माता:** Developer **Mono Sayyed** (Instagram: `@mono_bhai_786`)
                - **स्थान:** Shop No. 17, 1st Floor, Manish Market, Mumbai
                - **विशेषता:** Mobile OS और Smart Android Utility Applications
                - **ऑफिशियल रिलीज़:** **Mono Mobile Repair (v3.2.0.0)** अब APKPure पर उपलब्ध है

                बताइए, आज हम किस विषय पर बात करें?
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                Assalamualaikum! Main **Mono AI Chat (v1.0.0.0)** hoon — aapka friendly Indian AI assistant.

                ### Mere Baare Mein
                - **Creator:** Developer **Mono Sayyed** (Instagram: `@mono_bhai_786`)
                - **Location:** Shop No. 17, 1st Floor, Manish Market, Mumbai
                - **Specialty:** Mobile OS & Smart Android Utility Applications
                - **Official App Release:** **Mono Mobile Repair (v3.2.0.0)** APKPure par live available hai

                Main Hinglish, Hindi aur English teeno mein baat karta hoon. Aaj main aapki kya help kar sakta hoon?
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                Assalamualaikum! I am **Mono AI Chat (v1.0.0.0)**, a warm and helpful AI assistant crafted by Developer Mono Sayyed.

                ### Quick Highlights
                - **Creator:** Developer **Mono Sayyed** (`@mono_bhai_786`)
                - **Studio:** Shop No. 17, 1st Floor, Manish Market, Mumbai
                - **Specialty:** Mobile OS & Smart Android Utility Applications
                - **Official Release:** **Mono Mobile Repair (v3.2.0.0)** is officially live on APKPure

                I can chat with you naturally in English, Hinglish, or Hindi. What would you like to explore today?
            """.trimIndent()
        }
    }

    private fun buildMonoRepairReply(lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> """
                अस्सलामुअलैकुम! जी हाँ, **Mono Mobile Repair (Version v3.2.0.0)** Developer Mono Sayyed द्वारा ऑफिशियल रूप से रिलीज़ किया जा चुका है और **APKPure** पर उपलब्ध है (अपडेटेड: 2026-12-16)।

                - **डेवलपर:** Mono Sayyed (`@mono_bhai_786`), Manish Market, Mumbai
                - **वर्ज़न:** v3.2.0.0 (Mobile OS & Smart Android Utility)
                - आप नीचे दिए गए कार्ड से सीधे **APKPure** पर ऐप देख और डाउनलोड कर सकते हैं।
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                Assalamualaikum! Haan bilkul, **Mono Mobile Repair (Version v3.2.0.0)** Developer Mono Sayyed ka official release hai aur **APKPure** par live available hai (Updated: 2026-12-16).

                - **Developer:** Mono Sayyed (`@mono_bhai_786`), Manish Market, Mumbai
                - **Version:** v3.2.0.0 • Smart Android & Mobile Repair Utility
                - Aap neeche diye gaye card par tap karke seedha **APKPure** se download kar sakte hain.
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                Assalamualaikum! Yes, **Mono Mobile Repair (Version v3.2.0.0)** by Developer Mono Sayyed is officially released and available on **APKPure** (updated 2026-12-16).

                - **Developer:** Mono Sayyed (`@mono_bhai_786`), Manish Market, Mumbai
                - **Category:** Mobile OS & Smart Android Utility Applications
                - Tap the card below to open **Mono Mobile Repair v3.2.0.0** directly on APKPure.
            """.trimIndent()
        }
    }

    private fun buildCapabilitiesReply(lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> """
                अस्सलामुअलैकुम! मैं इन कामों में आपकी मदद कर सकता हूँ:

                - **बातचीत और सवाल-जवाब:** हिंदी, Hinglish और English में स्वाभाविक बातचीत
                - **ड्राफ्टिंग व लेखन:** ईमेल, मैसेज, स्टडी नोट्स और डेली प्लान बनाना
                - **कोडिंग और मोबाइल टिप्स:** Kotlin/Android उदाहरण और फोन के स्पीड/बैटरी टिप्स
                - **डॉक्यूमेंट व वॉइस:** फाइल का सार निकालना और वॉइस मोड में बात करना
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                Assalamualaikum! Main aapki kaafi cheezon mein madad kar sakta hoon:

                - **Hinglish, Hindi & English Chat:** Natural baat-cheet aur clear answers
                - **Writing & Drafting:** Polite emails, captions, study plans, aur daily routines
                - **Coding & Android Help:** Kotlin, Compose, ya basic programming examples
                - **Mobile Tips & Tools:** Phone storage/battery tips, quick math, aur file summaries
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                Assalamualaikum! Here is how I can help you right now:

                - **Multilingual Chat:** Natural conversations in English, Hinglish, and Hindi
                - **Writing & Planning:** Emails, captions, daily schedules, and study roadmaps
                - **Coding & Tech Tips:** Clean Kotlin/Android examples and device optimization advice
                - **Quick Utilities:** Instant calculations, time/date checks, and attached text summaries
            """.trimIndent()
        }
    }

    private fun buildTimeDateReply(lower: String, lang: ReplyLang): String {
        val now = Date()
        val timeText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
        val dateText = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(now)
        val onlyTime = "time" in lower || "baje" in lower || "waqt" in lower || "samay" in lower
        return when (lang) {
            ReplyLang.HINDI -> if (onlyTime) {
                "अभी समय है **$timeText** ($dateText)।"
            } else {
                "आज की तारीख **$dateText** है और अभी समय **$timeText** हो रहा है।"
            }
            ReplyLang.HINGLISH -> if (onlyTime) {
                "Abhi time hua hai **$timeText** ($dateText)."
            } else {
                "Aaj **$dateText** hai aur abhi time **$timeText** ho raha hai."
            }
            ReplyLang.ENGLISH -> if (onlyTime) {
                "The current time is **$timeText** ($dateText)."
            } else {
                "Today is **$dateText**, and the current time is **$timeText**."
            }
        }
    }

    private fun buildMathReply(raw: String, result: String, lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> "आपका उत्तर है: **$result**\n\n- गणना: `$raw = $result`"
            ReplyLang.HINGLISH -> "Iska jawab hai: **$result**\n\n- Calculation: `$raw = $result`"
            ReplyLang.ENGLISH -> "The result is **$result**.\n\n- Calculation: `$raw = $result`"
        }
    }

    private fun buildQuantumOrScienceReply(lower: String, lang: ReplyLang): String {
        if ("quantum" in lower) {
            return when (lang) {
                ReplyLang.HINDI -> """
                    ### क्वांटम फिजिक्स (आसान भाषा में)
                    हमारी रोज़मर्रा की दुनिया बड़े नियमों से चलती है, लेकिन **परमाणु (atoms)** और **इलेक्ट्रॉन** के बेहद छोटे स्तर पर प्रकृति के नियम अलग होते हैं:

                    - **सुपरपोज़िशन (Superposition):** एक कण देखने से पहले एक साथ कई अवस्थाओं में रह सकता है।
                    - **ऊर्जा के पैकेट (Quanta):** ऊर्जा लगातार नहीं, बल्कि छोटे-छोटे पैकेट में मिलती है।
                    - **एंटैंगलमेंट (Entanglement):** दो कण दूर होकर भी एक-दूसरे से जुड़े रह सकते हैं।
                """.trimIndent()

                ReplyLang.HINGLISH -> """
                    ### Quantum Physics (Simple Hinglish Mein)
                    Badi cheezon (jaise cricket ball ya car) ke rules simple hote hain, lekin jab hum **atoms aur electrons** ki chhoti duniya mein jaate hain toh rules badal jaate hain:

                    - **Energy Packets (Quanta):** Energy continuous nahi balki chhote-chhote packets mein chalti hai.
                    - **Superposition:** Jab tak aap observe nahi karte, ek tiny particle ek hi waqt mein multiple states mein ho sakta hai.
                    - **Entanglement:** Do particles door hone ke bawajood ek-doosre se connected behavior dikhate hain.
                """.trimIndent()

                ReplyLang.ENGLISH -> """
                    ### Quantum Physics Made Simple
                    Everyday objects follow classical physics, while tiny particles like **atoms and electrons** follow quantum rules:

                    - **Quanta:** Energy comes in tiny discrete packets rather than a smooth continuous stream.
                    - **Superposition:** Before measurement, a particle can exist across a blend of possible states.
                    - **Entanglement:** Two linked particles share instantaneous correlations regardless of distance.
                """.trimIndent()
            }
        }
        return buildGeneralConversationalReply(lower, lang, includeWarmSalam = false)
    }

    private fun buildDailyPlanReply(lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> """
                ### आज का संतुलित डेली प्लान
                - **सुबह (Morning Focus):** सबसे ज़रूरी काम के लिए 60–90 मिनट बिना डिस्टर्बेंस काम करें।
                - **दोपहर (Midday Execution):** कॉल, मैसेज और छोटे पेंडिंग काम निपटाएं, फिर 15 मिनट का ब्रेक लें।
                - **शाम (Review & Recharge):** कल की 3 मुख्य प्राथमिकताएं लिखें और परिवार या आराम के लिए समय निकालें।
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                ### Balanced Daily Plan (Hindi + English)
                - **Morning (Deep Focus):** Din ka sabse important kaam pehle 60–90 minutes bina phone distraction ke complete karein.
                - **Afternoon (Routine & Follow-ups):** Messages, emails, aur chhote tasks finish karein aur 15 min refresh break lein.
                - **Evening (Wrap-up & Rest):** Kal ke top 3 goals note karein aur apne liye relax karne ka time rakhein.
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                ### Balanced Daily Schedule
                - **Morning (Deep Focus):** Dedicate 60–90 distraction-free minutes to your highest-priority task.
                - **Afternoon (Collaboration & Errands):** Batch messages, calls, and routine chores with a short recharge break.
                - **Evening (Review & Unwind):** Write down tomorrow's top 3 priorities and step away from screens to rest.
            """.trimIndent()
        }
    }

    private fun buildDraftReply(raw: String, lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> """
                ### विनम्र ईमेल / मैसेज ड्राफ्ट
                **विषय:** त्वरित अपडेट और अनुरोध

                नमस्ते / अस्सलामुअलैकुम,

                उम्मीद है आप स्वस्थ और कुशल होंगे। मैं आपसे **${raw.take(60)}** के संबंध में संपर्क कर रहा हूँ। कृपया अपने सुविधाजनक समय पर अपनी प्रतिक्रिया साझा करें।

                धन्यवाद और सादर,
                [आपका नाम]
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                ### Polite Email / Message Draft
                **Subject:** Quick Follow-up & Request

                Assalamualaikum / Hello [Name],

                Umeed hai aap bilkul khairiyat se honge. Main aapse **${raw.take(60)}** ke silsile mein baat karna chahta hoon. Jab bhi aapko mauka mile, please apna update share kar dijiyega.

                Warm regards / Shukriya,
                [Aapka Naam]
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                ### Polite Email Draft
                **Subject:** Quick Follow-up

                Assalamualaikum / Hello [Name],

                I hope you are doing well. I'm reaching out regarding **${raw.take(60)}**. Please let me know what works best for you whenever you have a moment.

                Warm regards,
                [Your Name]
            """.trimIndent()
        }
    }

    private fun buildCodingReply(lower: String, lang: ReplyLang): String {
        val codeSample = """
            ```kotlin
            // Clean Kotlin Coroutine + StateFlow pattern
            suspend fun loadGreeting(name: String): String {
                return "Assalamualaikum, ${'$'}name!"
            }
            ```
        """.trimIndent()
        return when (lang) {
            ReplyLang.HINDI -> """
                ### कोडिंग और Android गाइड
                - पहले अपनी समस्या को छोटे स्टेप्स (Input -> Logic -> Output) में बांटें।
                - Android/Kotlin में UI को रिस्पॉन्सिव रखने के लिए `Coroutines` और `StateFlow` का उपयोग करें।

                $codeSample
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                ### Coding & Android Quick Guide
                - Code clean rakhne ke liye hamesha UI aur business logic ko alag (MVVM style) rakhein.
                - Async kaam ke liye `viewModelScope.launch` aur `StateFlow` best rehta hai:

                $codeSample

                Agar koi specific error ya function chahiye toh exact code paste karke poochiye!
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                ### Clean Coding Tip
                - Separate UI rendering from state and business logic using `ViewModel` and `StateFlow`.
                - Keep asynchronous tasks inside structured coroutine scopes:

                $codeSample

                Share the exact snippet or goal if you'd like me to tailor it further!
            """.trimIndent()
        }
    }

    private fun buildMobileTipReply(lower: String, lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> """
                ### मोबाइल केयर और रिपेयर टिप्स
                - **स्टोरेज व स्पीड:** कम से कम 15% स्टोरेज खाली रखें और भारी ऐप्स का कैश समय-समय पर साफ करें।
                - **बैटरी हेल्थ:** फोन को 20%–85% के बीच चार्ज रखने की कोशिश करें और ओरिजिनल चार्जर इस्तेमाल करें।
                - अगर आप **Mono Mobile Repair (v3.2.0.0)** ऐप ढूंढ रहे हैं, तो यह APKPure पर उपलब्ध है।
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                ### Smart Phone Care & Repair Tips
                - **Speed & Storage:** Phone mein kam se kam 15% free space rakhein aur unused apps/cache clear karte rahein.
                - **Battery & Charging:** Original cable/adapter use karein aur charging port ko dust-free rakhein.
                - **Network Issue:** Airplane mode 10 seconds ke liye ON/OFF karke SIM network refresh karein.

                Agar aap **Mono Mobile Repair (v3.2.0.0)** ke baare mein pooch rahe hain, toh woh APKPure par available hai!
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                ### Smartphone Care & Troubleshooting Tips
                - **Performance:** Keep at least 15% internal storage free and restart your phone weekly.
                - **Battery Health:** Use a certified charger and avoid leaving the device in high heat while charging.
                - **Connectivity:** Toggle Airplane Mode for 10 seconds to refresh cellular and Wi-Fi handshakes.
            """.trimIndent()
        }
    }

    private fun buildFunOrMotivationReply(lower: String, lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> "“हर बड़ा बदलाव एक छोटे से ईमानदार कदम से शुरू होता है।” आज का दिन आपका है — पूरे भरोसे के साथ आगे बढ़िए! ✨"
            ReplyLang.HINGLISH -> "\"Har bada kaam ek chhote se imandaar kadam se shuru hota hai.\" Himmat mat haariye, aap zaroor kamyab honge! ✨"
            ReplyLang.ENGLISH -> "\"Every great achievement begins with one small, consistent step.\" Keep going — you've got this! ✨"
        }
    }

    private fun buildAttachmentReply(
        lower: String,
        lang: ReplyLang,
        attachedImage: android.graphics.Bitmap?,
        attachedDocument: AttachedDocument?,
    ): String {
        if (attachedDocument != null) {
            val preview = attachedDocument.textContent
                ?.lineSequence()
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.take(4)
                ?.joinToString("\n- ")
            return when (lang) {
                ReplyLang.HINDI -> buildString {
                    appendLine("अस्सलामुअलैकुम! मैंने आपकी फाइल **${attachedDocument.name}** प्राप्त कर ली है।")
                    if (!preview.isNullOrBlank()) {
                        appendLine()
                        appendLine("### मुख्य अंश")
                        appendLine("- $preview")
                    } else {
                        appendLine("- फाइल प्रकार: `${attachedDocument.mimeType}`")
                    }
                    append("बताइए, इस फाइल में आप क्या बदलाव या जानकारी चाहते हैं?")
                }.trim()

                ReplyLang.HINGLISH -> buildString {
                    appendLine("Assalamualaikum! Mujhe aapki file **${attachedDocument.name}** mil gayi hai.")
                    if (!preview.isNullOrBlank()) {
                        appendLine()
                        appendLine("### Quick Highlights")
                        appendLine("- $preview")
                    } else {
                        appendLine("- File type: `${attachedDocument.mimeType}`")
                    }
                    append("Bataiye is document se aapko kya exact help chahiye?")
                }.trim()

                ReplyLang.ENGLISH -> buildString {
                    appendLine("Assalamualaikum! I've received **${attachedDocument.name}**.")
                    if (!preview.isNullOrBlank()) {
                        appendLine()
                        appendLine("### Key Lines")
                        appendLine("- $preview")
                    } else {
                        appendLine("- File type: `${attachedDocument.mimeType}`")
                    }
                    append("What specific part of this document would you like to focus on?")
                }.trim()
            }
        }

        val dims = if (attachedImage != null) "${attachedImage.width}×${attachedImage.height}px" else ""
        return when (lang) {
            ReplyLang.HINDI -> "अस्सलामुअलैकुम! आपकी फोटो ($dims) मिल गई है। आप इस इमेज से जुड़े किस विषय (जैसे कैप्शन, मोबाइल रिपेयर या जानकारी) में मदद चाहते हैं? थोड़ा विवरण लिखें।"
            ReplyLang.HINGLISH -> "Assalamualaikum! Aapki photo ($dims) attach ho gayi hai. Is photo ke baare mein aap kya jaanna chahte hain — caption, explanation, ya koi phone/tech tip? Thoda detail mein bataiye!"
            ReplyLang.ENGLISH -> "Assalamualaikum! I've received your photo ($dims). Let me know what you'd like to do with it — whether it's drafting a caption, troubleshooting a screen, or discussing what's shown!"
        }
    }

    private fun buildTaskBreakdownReply(trimmed: String, lang: ReplyLang): String {
        return when (lang) {
            ReplyLang.HINDI -> """
                ### एक्शन प्लान: ${trimmed.take(55)}
                - **स्टेप 1 (उच्च प्राथमिकता • 15 मिनट):** मुख्य लक्ष्य तय करें और ज़रूरी जानकारी इकट्ठा करें।
                - **स्टेप 2 (मुख्य कार्य • 30 मिनट):** पहला ड्राफ्ट या प्रैक्टिकल काम शुरू करें।
                - **स्टेप 3 (रिव्यू • 10 मिनट):** अंतिम जांच करें और काम पूरा करें।
            """.trimIndent()

            ReplyLang.HINGLISH -> """
                ### Action Plan: ${trimmed.take(55)}
                - **Step 1 (High Priority • 15 min):** Exact goal clear karein aur zaroori details ek jagah note karein.
                - **Step 2 (Core Work • 30 min):** Sabse important part sabse pehle execute karein.
                - **Step 3 (Final Check • 10 min):** Quick review karke final result save/share karein.
            """.trimIndent()

            ReplyLang.ENGLISH -> """
                ### Action Plan: ${trimmed.take(55)}
                - **Step 1 (High Priority • 15 min):** Clarify the main outcome and gather what you need.
                - **Step 2 (Core Execution • 30 min):** Complete the primary deliverable without distractions.
                - **Step 3 (Quick Review • 10 min):** Polish the details and wrap up.
            """.trimIndent()
        }
    }

    private fun buildFollowUpReply(lastTopic: String, lang: ReplyLang): String {
        val snippet = lastTopic.take(45).ifBlank { "is topic" }
        return when (lang) {
            ReplyLang.HINDI -> "ज़रूर! **$snippet** को आगे बढ़ाते हुए — आप इसमें से किस हिस्से का उदाहरण, आसान व्याख्या या स्टेप-बाय-स्टेप प्लान चाहते हैं? बस बताइए।"
            ReplyLang.HINGLISH -> "Bilkul! **$snippet** par aur detail ke liye aap bataiye kya main iska **step-by-step example** doon ya **short summary** banaoon?"
            ReplyLang.ENGLISH -> "Sure! Expanding on **$snippet** — would you like a **step-by-step example**, a **quick summary**, or practical next steps?"
        }
    }

    private fun buildGeneralConversationalReply(
        trimmed: String,
        lang: ReplyLang,
        includeWarmSalam: Boolean,
    ): String {
        val opener = if (includeWarmSalam) "Assalamualaikum! " else ""
        val topic = trimmed.take(70)
        return when (lang) {
            ReplyLang.HINDI -> buildString {
                if (includeWarmSalam) appendLine("अस्सलामुअलैकुम!")
                appendLine("आपका सवाल **\"$topic\"** अच्छा है। मैं इस पर आपकी पूरी मदद करने के लिए तैयार हूँ:")
                appendLine()
                appendLine("- थोड़ा और संदर्भ बताएं कि आपको **आसान सारांश**, **प्रैक्टिकल उदाहरण**, या **ड्राफ्ट** में से क्या चाहिए")
                append("- आप चाहें तो मुझे **हिंदी, Hinglish या English** में अगला निर्देश दे सकते हैं")
            }.trim()

            ReplyLang.HINGLISH -> buildString {
                appendLine("${opener}Bilkul, aapka sawal **\"$topic\"** samajh aa gaya!")
                appendLine()
                appendLine("- Aap batayein ismein aapko **short explanation**, **step-by-step guide**, ya **ready-to-use draft** chahiye?")
                append("- Main Hinglish, Hindi aur English teeno mein aapki help karne ke liye yahin hoon.")
            }.trim()

            ReplyLang.ENGLISH -> buildString {
                appendLine("${opener}Got it — I'd be happy to help with **\"$topic\"**!")
                appendLine()
                appendLine("- Let me know if you prefer a **quick summary**, a **step-by-step breakdown**, or a **polished draft**.")
                append("- Feel free to share any extra details and we'll jump right in.")
            }.trim()
        }
    }

    private fun isGreetingOrHowAreYou(lower: String): Boolean {
        val tokens = lower.split(Regex("[^a-zA-Z]+")).filter { it.isNotBlank() }
        val directGreetings = setOf(
            "hi", "hello", "hey", "hii", "hiii", "salam", "salaam", "assalamualaikum",
            "assalam", "walaikum", "namaste", "namaskar", "goodmorning", "morning",
        )
        if (tokens.any { it in directGreetings } && tokens.size <= 7) {
            return true
        }
        return containsAny(
            lower,
            listOf(
                "kaise ho", "kya haal", "how are you", "how r u",
                "good morning", "good evening", "good afternoon",
                "नमस्ते", "अस्सलामु", "सलाम", "कैसे हैं", "कैसे हो", "क्या हाल",
            ),
        )
    }

    private fun isThanksOrFarewell(lower: String): Boolean {
        return containsAny(
            lower,
            listOf(
                "thank", "shukriya", "jazakallah", "dhanyavad", "bye", "allah hafiz",
                "khuda hafiz", "alvida", "good night",
                "शुक्रिया", "धन्यवाद", "अलविदा", "अल्लाह हाफ़िज़",
            ),
        )
    }

    private fun mentionsMonoMobileRepair(lower: String): Boolean {
        return "mono mobile repair" in lower || "apkpure" in lower || ("repair" in lower && "mono" in lower) || "v3.2.0.0" in lower
    }

    private fun isCallingMonoCasually(lower: String): Boolean {
        val cleaned = lower.replace(Regex("[^a-zA-Z\\s]"), " ").trim().replace(Regex("\\s+"), " ")
        return cleaned in setOf(
            "mono", "mono bhai", "bhai", "hey mono", "hi mono", "hii mono", "hello mono",
            "assalamualaikum mono", "salam mono", "mono ji", "mono ai", "mono ai chat",
        )
    }

    private fun asksAboutIdentityOrDeveloper(lower: String): Boolean {
        return containsAny(
            lower,
            listOf(
                "who are you", "tell me about yourself", "about yourself", "tum kaun", "kaun ho",
                "aap kaun", "your name", "tera naam", "aapka naam", "who made you", "who created",
                "kisne banaya", "developer", "mono sayyed", "mono_bhai", "manish market",
                "कौन हैं", "कौन हो", "आपका नाम", "किसने बनाया", "डेवलपर",
            ),
        )
    }

    private fun asksWhatCanYouDo(lower: String): Boolean {
        return containsAny(
            lower,
            listOf("what can you do", "kya kar sakte", "your features", "help me", "madad kar", "क्या कर सकते", "मदद"),
        )
    }

    private fun isFollowUpRequest(lower: String): Boolean {
        return lower in setOf("more", "aur", "aur batao", "details", "explain more", "continue", "aage batao", "और बताओ")
    }

    private fun asksTimeOrDate(lower: String): Boolean {
        return containsAny(
            lower,
            listOf(
                "what time", "current time", "time kya", "kitne baje", "aaj date",
                "today's date", "todays date", "aaj ka din", "which day",
                "समय", "तारीख", "कितने बजे",
            ),
        )
    }

    private fun evaluateSimpleMath(raw: String): String? {
        val match = Regex("^\\s*(?:what is|calculate|calc|solve)?\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/x×])\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\??\\s*$", RegexOption.IGNORE_CASE)
            .find(raw) ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDoubleOrNull() ?: return null
        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*", "x", "X", "×" -> a * b
            "/" -> if (b == 0.0) return null else a / b
            else -> return null
        }
        return if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res)
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean {
        return keywords.any { it in text }
    }

    private suspend fun streamWords(
        fullText: String,
        onDelta: suspend (String) -> Unit,
    ) {
        val words = fullText.split(Regex("(?<=\\s)"))
        for (chunk in words) {
            currentCoroutineContext().ensureActive()
            onDelta(chunk)
            delay(16L)
        }
    }
}
