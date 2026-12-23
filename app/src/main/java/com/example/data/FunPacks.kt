package com.example.data

import com.example.model.AiPersona
import com.example.model.ChatMessage
import com.example.model.DoodlePoint
import com.example.model.DoodleStroke
import com.example.model.GhostwriterOption
import com.example.model.LikelyState
import com.example.model.MessageEffect
import com.example.model.MessageKind
import com.example.model.MessageSender
import com.example.model.NewsState
import com.example.model.QuizState
import com.example.model.SoundEffectType
import com.example.model.TruthsState
import kotlin.random.Random

/**
 * Rich built-in offline library of 90+ Roman Urdu & English jokes, shayari,
 * playful roasts, couple/bestie prompts, dares, icebreakers, and game packs.
 */
object FunPacks {

    val roasts: List<String> = listOf(
        "Itna slow reply? Lagta hai messages pigeon se bhej rahe ho! 🕊️",
        "Tumhari typing speed dekh ke mere charger ne bhi haar maan li. 🔋😂",
        "Chai ke bina tumhara dimaag Windows 95 ki tarah hang hota hai. ☕💻",
        "Plot twist: tumhara 'on the way' matlab abhi blanket se nikle bhi nahi! 🛏️",
        "Tum woh legend ho jo alarm snooze kar ke dream ka season 2 dekh leta hai. ⏰",
        "Brain.exe has stopped responding — please insert biryani or chai immediately! 🍛",
        "Tumhare 'hmm' mein itni energy hai jitni 1% phone battery mein hoti hai. 🪫",
        "WiFi signal aur tumhara mood — dono achanak gayab ho jaate hain! 📶",
        "If overthinking was an Olympic sport, you'd have 47 gold medals already. 🥇",
        "Tumhari playlist dekh ke DJ bhi confuse ho gaya ke rona hai ya naachna hai. 🎧",
        "You say 'I'm fine' with the same confidence as a broken umbrella in monsoon. ☔",
        "Gym membership ki duaen bhi ab tumhein yaad karti hain. 🏋️😂",
        "Tumhara humor itna dry hai ke cactus bhi paani maang raha hai! 🌵",
        "Breaking: scientist discovered a new slow element — tumhara seen-to-reply time! 🔬",
        "Tere jokes itne purane hain ke unke paas museum ticket hona chahiye. 🏛️"
    )

    val shayari: List<String> = listOf(
        "Chai ki garmaahat aur teri hansi,\nDono mil jaayein toh duniya haseen lagti hai. ☕❤️",
        "Log kehte hain waqt sab badal deta hai,\nPar teri ek notification poora din sanwaar deti hai. 💌",
        "Na chaand chahiye na sitaaron ka jahaan,\nBas ek cup chai aur tera saath yahaan. 🌙☕",
        "Dil ne kaha kuch khaas likh doon,\nPhir yaad aaya tera naam hi kaafi hai. ✨",
        "Baarish ki boondein jab khidki pe girti hain,\nHar ek qatre mein bas teri baat chalti hai. 🌧️❤️",
        "Thodi si masti, thodi si ladaayi,\nYahi toh hoti hai asli dosti aur pyaar ki bahaar aayi. 🌸",
        "Screen pe tera 'typing...' dekh kar hi,\nChehre pe achanak muskaan aa jaati hai. 😊",
        "Khwaabon mein bhi ab tu chai pilata hai,\nNeend tootti hai toh dil muskuraata hai. ☕✨",
        "Sab kuch bhool jaaun agar tu saamne ho,\nBas tera mood achha aur phone charge ho! 😂❤️",
        "Dosti ho ya mohabbat, ek hi usool hai,\nJo late reply pe bhi hans de, wohi sabse cool hai. 💫",
        "Teri baaton mein kuch ajeeb si baat hai,\nBina shor ke bhi poori mehfil aabaad hai. 🎶",
        "Sitaaron se zyada chamak teri aankhon mein hai,\nAur saari khushiyan teri chhoti si baaton mein hain. ⭐"
    )

    val coachPrompts: List<String> = listOf(
        "Bestie Check ✨: Aaj ek chhoti si cheez batao jisne tumhein genuinely smile karwaya?",
        "Honest vibe check: If we had a teleport button right now, where are we going for food? 🍕",
        "Tell the other person one tiny habit of theirs that secretly makes you happy. 🥹",
        "Chai Date Rule: No phones for 20 minutes, sirf random funny stories! Deal? ☕",
        "Rate this week from 1–10 and pick one mini-reward you both deserve tonight. 🎉",
        "Memory prompt: What's the funniest moment we still laugh about out of nowhere? 😂",
        "Warm reminder: You don't need a big occasion to hype each other up. Drop a real compliment now! 💖",
        "Late-night talk starter: What's a dream destination you'd actually pack for tomorrow? ✈️",
        "Love language quickie: Words, quality time, snacks, or memes? Pick your top 2! 🥰",
        "Teamwork challenge: Plan one silly 10-minute mini-adventure for this weekend! 🚀",
        "What song instantly reminds you of our best hangout or chat? Dedicate it right now! 🎵",
        "Grateful check: Name one thing you appreciate about this conversation right now. 🌷"
    )

    val icebreakers: List<String> = listOf(
        "Boredom Alert busted! Quick: Pineapple on pizza — crime or masterpiece? 🍕",
        "Zero dry replies allowed! Tell me the last weird dream you remember. 🌙",
        "Mini-dare: Send your most dramatic 3-word movie trailer about today! 🎬",
        "Sawal #1: Biryani with aloo or without aloo? Choose wisely, dosti on the line! 🍛",
        "Quick fire: Chai or Coffee? Mountains or Beach? Early bird or Owl? Go! ⚡",
        "Send a Scratch-to-Reveal compliment right now — make the chat fun again! 🎁",
        "If you got 1 lakh rupees to spend in 1 hour on something silly, what do you buy? 💸",
        "Confession time: What's the most useless talent you secretly have? 😂",
        "Drop a Breaking News headline about what happened in your day! 📺",
        "Would you rather talk like a cartoon for a day or only reply in shayari? 🎭",
        "Hit the Spin Wheel right now — no backing out from the dare! 🎡",
        "Describe your current mood using only food emojis! 🌮🍦☕"
    )

    val wheelSlices: List<Pair<String, String>> = listOf(
        "Truth" to "What's one silly secret you've never typed in this chat? 🤫",
        "Dare" to "Send your funniest exaggerated self-compliment in SLAM style! 💥",
        "Free Chai" to "Official coupon! Whoever spun owes the other person a piping hot chai! ☕",
        "Roast" to "Deliver a loving 1-line roast — zero mercy, maximum laughter! 🔥",
        "Compliment" to "Type 3 genuine things you adore about the other person! 💖",
        "Song Dedicate" to "Pick a Bollywood or English song title that matches our vibe right now! 🎵"
    )

    val likelyPrompts: List<String> = listOf(
        "Who's more likely to say '5 min mein pahunch gaya' from bed? 🛏️",
        "Who's more likely to order extra fries after saying 'I'm not hungry'? 🍟",
        "Who's more likely to fall asleep mid-movie? 😴",
        "Who's more likely to laugh during a serious moment? 😂",
        "Who's more likely to forget where they put their phone while holding it? 📱",
        "Who's more likely to plan a whole trip and cancel for chai? ☕",
        "Who's more likely to cry at a cute puppy video? 🥺",
        "Who's more likely to reply in their head and forget to hit send? 💭",
        "Who's more likely to survive a zombie apocalypse? 🧟",
        "Who's more likely to spend 20 minutes choosing a restaurant menu? 🍽️",
        "Who's more likely to start singing loudly in the car? 🎤",
        "Who's more likely to adopt 5 stray cats? 🐱",
        "Who's more likely to win an argument using old screenshots? 🧾",
        "Who's more likely to wake up hungry at 2 AM? 🌙",
        "Who's more likely to accidentally like a 2019 post? 💀",
        "Who's more likely to become famous for a random meme? 📸",
        "Who's more likely to turn a simple story into a full Netflix drama? 🍿",
        "Who's more likely to share their last slice of pizza? 🍕"
    )

    data class QuizQuestion(val question: String, val options: List<String>)

    val quizQuestions: List<QuizQuestion> = listOf(
        QuizQuestion("Ideal weekend vibe?", listOf("Late-night chai drive", "Cozy movie marathon", "Street food crawl")),
        QuizQuestion("Best midnight snack?", listOf("Maggi / Noodles", "Leftover biryani", "Ice cream tub")),
        QuizQuestion("Texting energy?", listOf("Voice note essays", "Rapid-fire memes", "Dramatic one-liners")),
        QuizQuestion("Dream mini-trip?", listOf("Snowy mountains", "Sunny beach sunset", "Old city café hop")),
        QuizQuestion("Superpower choice?", listOf("Teleport anywhere", "Read minds (maybe)", "Pause time for naps")),
        QuizQuestion("Movie night pick?", listOf("Comedy chaos", "Mystery thriller", "Classic rom-com")),
        QuizQuestion("Morning mood?", listOf("Chai first, talk later", "Ready to conquer", "5 more snoozes"))
    )

    val truthsPacks: List<TruthsState> = listOf(
        TruthsState(
            statements = listOf(
                "I once drank salt-tea by mistake and pretended it tasted great ☕",
                "I have 14 unread alarms named 'PLEASE WAKE UP' ⏰",
                "I've never eaten Maggi after midnight in my whole life 🍜"
            ),
            lieIndex = 2,
            authorLabel = "Zoya Bot"
        ),
        TruthsState(
            statements = listOf(
                "I talk to myself while deciding what to order on food apps 🍕",
                "I finished a full season of a show without skipping one intro 📺",
                "I always reply to messages within 3 seconds flat ⚡"
            ),
            lieIndex = 2,
            authorLabel = "Zoya Bot"
        ),
        TruthsState(
            statements = listOf(
                "My camera roll has more screenshots of memes than selfies 📸",
                "I hate rainy weather and warm pakoras 🌧️",
                "I rehearse funny comebacks 2 hours after the argument ends 😂"
            ),
            lieIndex = 1,
            authorLabel = "Zoya Bot"
        )
    )

    val newsTemplates: List<NewsState> = listOf(
        NewsState(
            headline = "ZOYA DECLARES EMERGENCY CHAI SHORTAGE",
            subheadline = "Experts warn productivity has dropped to 0.4% until samosas arrive.",
            tag = "BREAKING NEWS"
        ),
        NewsState(
            headline = "SUSPECT CLAIMS 'BAS 5 MINUTE MEIN'",
            subheadline = "Sources confirm suspect has not even located their left shoe yet.",
            tag = "EXCLUSIVE"
        ),
        NewsState(
            headline = "SCIENTISTS SHOCKED BY DRY 'HMM' REPLY",
            subheadline = "FunChat Anti-Boredom Radar immediately dispatched emergency memes.",
            tag = "LIVE ALERT"
        ),
        NewsState(
            headline = "BESTIE OF THE YEAR AWARD ANNOUNCED",
            subheadline = "Winner promises free pizza, zero judgment, and premium roasts.",
            tag = "TRENDING"
        )
    )

    val dryReplies: Set<String> = setOf(
        "hmm", "hm", "hmmm", "ok", "k", "kk", "okay", "accha", "acha", "achha",
        "theek", "thik", "oh", "lol", "nice", "yup", "yes", "no", "nah", "meh", "bye", "cool", "kk"
    )

    val botCasualReplies: List<String> = listOf(
        "Oye hoye! Ab aaya na chat mein asli masala! 🔥",
        "Wait a second — chai garam kar rahi hoon, yeh baat toh detail mein sunao! ☕",
        "Haha legend move! Honestly I'm taking notes right now 😂",
        "Sahi ja rahe ho! Drop a Doodle or spin the Fun Wheel next? 🎡",
        "Plot twist incoming… I can feel the drama meter hitting 100%! 🍿",
        "Arey waah, mood set ho gaya! Try long-pressing Send for Slam or Scratch reveal! 🎁",
        "10/10 vibe! Want me to fire a Soundboard cricket chirp or victory fanfare? 🥁",
        "Dil khush kar diya! Ek kaam karo, tap the AI Spark for a cheeky Roman Urdu shayari! ✨",
        "No way 😂 okay now I need a Breaking News headline about this!",
        "Approved by the Official Dost Council™! 👑"
    )

    fun isDryReply(text: String): Boolean {
        val clean = text.trim().lowercase().replace(Regex("[^a-z]"), "")
        if (clean.isEmpty()) return false
        return clean in dryReplies || clean.length <= 2
    }

    fun pickOfflineReply(persona: AiPersona, prompt: String): String {
        val lower = prompt.lowercase()
        // Smart offline topic matching for common intents even without an API key
        when {
            "meme" in lower -> return "TOP: ME SAYING 'BAS 5 MIN'\nBOTTOM: STILL IN BLANKET 2 HOURS LATER 😂"
            "urdu" in lower && ("translate" in lower || "meaning" in lower) ->
                return "Offline quick tip: Add a Gemini API key in Settings for instant full translation — tab tak chai peelo! ☕"
            "translate" in lower ->
                return "Offline mode can't run live translations yet. Add an optional Gemini key in Settings for instant multi-language replies! ✨"
            "code" in lower || "kotlin" in lower || "python" in lower || "study" in lower || "exam" in lower ->
                return "Study/Code boost 📚: Break the task into 25-min focus sprints, solve 1 small bug/problem at a time, and reward yourself with chai! (Add a Gemini key in Settings for full live tutoring.)"
            "advice" in lower || "help" in lower || "sad" in lower || "stress" in lower ->
                return "Deep breath 💛 One step at a time — drink some water, text someone who makes you laugh, and remember tough hours pass fast!"
            "joke" in lower -> return roasts.random()
            "shayari" in lower || "poetry" in lower -> return shayari.random()
            "hype" in lower || "compliment" in lower -> return "Certified legend vibes right here — keep shining, everyone notices your energy! 🔥👑"
            "chai" in lower && persona == AiPersona.ROASTER -> return "Tumhari chai bina meri yaad ke hamesha feeki reh jaati hai, maan jao! ☕😂"
            "late" in lower || "time" in lower -> if (persona == AiPersona.ROASTER) return roasts[3]
            "food" in lower || "hungry" in lower || "pizza" in lower || "biryani" in lower ->
                return "Bhookh ka button tumhara hamesha ON rehta hai — fridge ko bhi dar lagta hai! 🍕🍛"
        }
        return when (persona) {
            AiPersona.ALL_TYPE -> coachPrompts.random()
            AiPersona.ROASTER -> roasts.random()
            AiPersona.SHAYAR -> when {
                "chai" in lower -> shayari[0]
                "rain" in lower || "baarish" in lower -> shayari[4]
                else -> shayari.random()
            }
            AiPersona.COACH -> coachPrompts.random()
            AiPersona.GHOSTWRITER -> {
                val opts = ghostwriterOptions(prompt)
                "Try one of these replies:\n• Funny: ${opts[0].text}\n• Cute: ${opts[1].text}\n• Savage: ${opts[2].text}"
            }
        }
    }

    fun suggestRepliesOffline(latestMessage: String): List<String> {
        val opts = ghostwriterOptions(latestMessage)
        return opts.map { it.text.take(44) }
    }

    fun ghostwriterOptions(sourceText: String): List<GhostwriterOption> {
        val topic = sourceText.trim().take(28).ifBlank { "that" }
        val lower = sourceText.lowercase()
        return when {
            "chai" in lower || "coffee" in lower -> listOf(
                GhostwriterOption("Funny", "😂", "Pehle chai pilaao, phir emotional support free!"),
                GhostwriterOption("Cute", "🥰", "Chai aur tum — meri favorite therapy!"),
                GhostwriterOption("Savage", "🔥", "Make it two cups, aur bill tumhara!")
            )
            "sorry" in lower -> listOf(
                GhostwriterOption("Funny", "😂", "Maafi accepted… bas biryani tax lagega!"),
                GhostwriterOption("Cute", "🥰", "It's okay, tumse zyada der gussa nahi reh sakta!"),
                GhostwriterOption("Savage", "🔥", "Screenshot le liya hai, next time kaam aayega!")
            )
            "miss" in lower -> listOf(
                GhostwriterOption("Funny", "😂", "Acha? Kitna miss kiya — chai jitna ya biryani jitna?"),
                GhostwriterOption("Cute", "🥰", "Missing you twice as much right now! ❤️"),
                GhostwriterOption("Savage", "🔥", "Miss karna band karo aur plan banao!")
            )
            else -> listOf(
                GhostwriterOption("Funny", "😂", "Plot twist of the century — '$topic' ko Oscar do!"),
                GhostwriterOption("Cute", "🥰", "Honestly, talking with you makes everything 10x better ✨"),
                GhostwriterOption("Savage", "🔥", "Bold statement! Proof dikhao warna chai fine lagega! ☕")
            )
        }
    }

    fun pickBotResponse(userText: String): String {
        val lower = userText.lowercase()
        return when {
            isDryReply(userText) -> listOf("hmm...", "ok!", "accha?").random()
            "chai" in lower -> "Did someone say CHAI?! Cardamom + extra adrak, right now! ☕🔥"
            "hi" == lower.trim() || "hello" in lower || "salam" in lower -> "Wa Alaikum Salam / Heyy! Ready for chaos, shayari, or mini-games? 🎉"
            "love" in lower || "cute" in lower -> "Awww stahp! Sending good vibes your way! ❤️✨"
            "game" in lower || "play" in lower -> "Yasss! Tap the Games icon below — let's spin the wheel or duel in Tic-Tac-Toe! 🎮"
            "joke" in lower || "roast" in lower -> roasts.random()
            "shayari" in lower || "poetry" in lower -> shayari.random()
            "bye" in lower || "sleep" in lower -> "Sweet dreams! Don't forget to star your favorite chat moments on the Memory Wall ⭐"
            else -> botCasualReplies.random()
        }
    }

    fun demoSeedMessages(): List<ChatMessage> {
        val now = System.currentTimeMillis()
        val sampleHeartDoodle = listOf(
            DoodleStroke(
                colorHex = 0xFFFF5E7E,
                widthDp = 8f,
                points = buildHeartPoints()
            )
        )
        return listOf(
            ChatMessage(
                id = "seed_1",
                sender = MessageSender.SYSTEM,
                senderName = "FunChat",
                text = "Demo Mode is live with Zoya Bot! Connect 2 Phones anytime in Settings for an AES-256 encrypted room.",
                timestamp = now - 900_000L
            ),
            ChatMessage(
                id = "seed_2",
                sender = MessageSender.FRIEND,
                senderName = "Zoya Bot",
                text = "Assalam-o-Alaikum & welcome to FunChat! Ready for chai, roasts, shayari & mini-games? ☕✨",
                timestamp = now - 780_000L,
                reactions = mapOf("❤️" to 1, "🔥" to 1)
            ),
            ChatMessage(
                id = "seed_3",
                sender = MessageSender.FRIEND,
                senderName = "Zoya Bot",
                text = "Scratch this mystery card to reveal today's vibe!",
                timestamp = now - 640_000L,
                effect = MessageEffect.SCRATCH,
                replyPreview = null,
                isPinned = true
            ).copy(text = "Secret note: You're officially the funniest person on this chat today! Keep shining ✨💖"),
            ChatMessage(
                id = "seed_4",
                sender = MessageSender.FRIEND,
                senderName = "Zoya Bot",
                text = "Badum-Tss!",
                timestamp = now - 510_000L,
                kind = MessageKind.SOUND,
                soundType = SoundEffectType.BADUM_TSS
            ),
            ChatMessage(
                id = "seed_5",
                sender = MessageSender.FRIEND,
                senderName = "Zoya Bot",
                text = "Made a quick live doodle — tap to replay stroke-by-stroke!",
                timestamp = now - 390_000L,
                kind = MessageKind.DOODLE,
                doodleStrokes = sampleHeartDoodle,
                isPinned = true
            ),
            ChatMessage(
                id = "seed_6",
                sender = MessageSender.AI,
                senderName = "@AI Shayar",
                text = shayari.first(),
                timestamp = now - 240_000L,
                kind = MessageKind.AI_REPLY,
                aiPersona = AiPersona.SHAYAR,
                sentToLiveAi = false,
                isPinned = true
            ),
            ChatMessage(
                id = "seed_7",
                sender = MessageSender.FRIEND,
                senderName = "Zoya Bot",
                text = "Who's more likely?",
                timestamp = now - 110_000L,
                kind = MessageKind.GAME_LIKELY,
                likelyState = LikelyState(
                    prompt = likelyPrompts[0],
                    friendVote = "FRIEND"
                )
            )
        )
    }

    private fun buildHeartPoints(): List<DoodlePoint> {
        val pts = mutableListOf<DoodlePoint>()
        val steps = 42
        for (i in 0..steps) {
            val t = (i.toDouble() / steps) * (Math.PI * 2.0)
            val hx = 16.0 * Math.pow(kotlin.math.sin(t), 3.0)
            val hy = -(13.0 * kotlin.math.cos(t) - 5.0 * kotlin.math.cos(2 * t) - 2.0 * kotlin.math.cos(3 * t) - kotlin.math.cos(4 * t))
            val nx = ((hx / 22.0) * 0.5 + 0.5).toFloat().coerceIn(0.08f, 0.92f)
            val ny = ((hy / 22.0) * 0.5 + 0.5).toFloat().coerceIn(0.08f, 0.92f)
            pts.add(DoodlePoint(nx, ny, i * 28L))
        }
        return pts
    }

    fun soloAiSeedMessages(): List<ChatMessage> {
        val now = System.currentTimeMillis()
        return listOf(
            ChatMessage(
                id = "ai_seed_1",
                sender = MessageSender.SYSTEM,
                senderName = "FunChat",
                text = "Solo @AI Companion is 100% private & local — messages here are never synced to any Firebase room.",
                timestamp = now - 300_000L
            ),
            ChatMessage(
                id = "ai_seed_2",
                sender = MessageSender.AI,
                senderName = "@AI Shayar",
                text = "Salaam! I'm your solo sidekick — switch between Roaster 😂, Shayar ❤️, Bestie Coach 🥰, or Ghostwriter ✍️ anytime!",
                timestamp = now - 220_000L,
                kind = MessageKind.AI_REPLY,
                aiPersona = AiPersona.COACH,
                sentToLiveAi = false
            ),
            ChatMessage(
                id = "ai_seed_3",
                sender = MessageSender.AI,
                senderName = "@AI Shayar",
                text = shayari[2],
                timestamp = now - 120_000L,
                kind = MessageKind.AI_REPLY,
                aiPersona = AiPersona.SHAYAR,
                sentToLiveAi = false,
                isPinned = true
            )
        )
    }

    fun randomLikelyPrompt(): String = likelyPrompts[Random.nextInt(likelyPrompts.size)]
    fun randomTruthsPack(): TruthsState = truthsPacks[Random.nextInt(truthsPacks.size)]
    fun randomNewsTemplate(): NewsState = newsTemplates[Random.nextInt(newsTemplates.size)]

    val giftCoupons: List<com.example.model.GiftState> = listOf(
        com.example.model.GiftState("1 Free Chai Voucher ☕", "Redeem anytime for one piping hot chai + zero excuses!", "CHAI-VIP-01"),
        com.example.model.GiftState("1 Movie Night Pass 🎬", "You pick the movie, snacks & blanket seat tonight!", "FLICK-24"),
        com.example.model.GiftState("1 Penalty-Free Apology 🏳️", "Instant peace treaty card — valid for one silly mistake!", "PEACE-OK"),
        com.example.model.GiftState("Your Choice Dinner 🍕", "Biryani, pizza, burger or street food — your call!", "FEAST-GO")
    )

    val vibeNotePresets: List<String> = listOf(
        "Chai craving ☕",
        "Bored, roast me 😂",
        "Movie night? 🍿",
        "Need biryani ASAP 🍛",
        "Sending good vibes ✨",
        "Late night playlist 🎧"
    )

    val truthCards: List<String> = listOf(
        "Sach batao: last time tumne 'on the way' bhej ke bed se nahi uthe the kab? 🛏️",
        "What's the funniest excuse you've ever used to skip plans? 😂",
        "Apni gallery ka sabse weird screenshot kya hai? 📸",
        "If you could erase one awkward chat memory forever, which one? 🙈",
        "Sabse zyada kis cheez pe overthink karte ho raat 2 baje? 🌙",
        "Have you ever typed a huge reply and deleted it all to send 'ok'? 👀",
        "Tumhara secret comfort snack kya hai jo sabse chhupa ke khate ho? 🍜",
        "What's a movie everyone loves that you secretly find boring? 🎬",
        "Kis dost ka laugh sun ke tum khud hansna shuru kar dete ho? 🤣",
        "Have you ever blamed WiFi when you actually just fell asleep? 📶",
        "What's one silly fear you still have? 🫣",
        "Aaj tak ka sabse bada impulse buy kya tha? 💸",
        "Who in your circle takes 3 business days to reply? 🕊️",
        "What song do you sing dramatically when nobody's listening? 🎤",
        "Pehli mulaqat mein mere baare mein sabse pehla khayal kya tha? ✨"
    )

    val dareCards: List<String> = listOf(
        "Send a 5-second voice note in the Chipmunk preset saying 'I owe you chai!' 🐿️",
        "Type your next 3 messages strictly in pure Roman Urdu shayari! ❤️",
        "Post a Breaking News card about your own laziness today! 📺",
        "Draw a masterpiece doodle of the other person in 20 seconds! 🎨",
        "Send a SLAM message hyping yourself up like a movie hero! 💥",
        "Drop a Scratch-to-Reveal secret compliment right now! 🎁",
        "Send an Old Man voice note giving dramatic life advice! 👴",
        "Change your Vibe Note to something hilarious for the next hour! ✍️",
        "Hit the Soundboard Crickets after your own next joke! 🦗",
        "Confess your last 3 food cravings using ONLY emojis! 🍕☕",
        "Send a Deep Bass voice note reading the last message like a trailer narrator! 🎸",
        "Give a 3-sentence Oscar speech thanking chai and biryani! 🏆",
        "Launch a Live Poll asking the weirdest question you can invent! 📊",
        "Send a genuine hype compliment using the Sweet Hype vibe! 💖",
        "Start a Tic-Tac-Toe duel right now — loser owes samosas! ⚔️"
    )

    val rapidFireCards: List<String> = listOf(
        "Chai ☕ ya Coffee? Jaldi choose karo!",
        "Biryani with aloo or NO aloo? 🍛",
        "Late night drive ya Cozy rain movie? 🌧️",
        "Mountains 🏔️ ya Beach sunset 🌅?",
        "Calls ya Voice notes Essays? 🎙️",
        "Pizza slice 🍕 ya Crispy samosa? 🥟",
        "Early bird 🌅 ya Certified night owl 🦉?",
        "Unlimited travel ya Unlimited free food? ✈️",
        "Comedy chaos ya Mystery thriller? 🎬",
        "Instant text back ya Mystery ghost mode? 😂",
        "Sweet dessert 🍦 ya Spicy street food 🌶️?",
        "Read minds for 1 day ya Time travel 1 hour? ⏳",
        "Spotify playlist ya Road trip karaoke? 🎶",
        "Cute cats 🐱 ya Goofy dogs 🐶?",
        "Surprise gift box 🎁 ya Planned dinner date? 🍕"
    )

    fun deckForCategory(category: String): List<String> = when (category) {
        "TRUTH" -> truthCards
        "DARE" -> dareCards
        "RAPID" -> rapidFireCards
        else -> truthCards + dareCards + rapidFireCards
    }
}
