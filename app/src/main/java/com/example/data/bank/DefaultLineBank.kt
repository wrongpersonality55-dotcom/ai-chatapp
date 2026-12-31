package com.example.data.bank

import com.example.data.model.Mood
import com.example.data.model.ReplyLine

object DefaultLineBank {

    private fun entry(
        text: String,
        mood: Mood,
        keywords: String = "",
        time: String = "any",
        lang: String = "mix",
        tone: String = "warm",
        shard: String = ReplyLine.BUILTIN_SHARD
    ): ReplyLine {
        return ReplyLine(
            text = text,
            category = mood.key,
            keywords = keywords,
            timeOfDay = time,
            language = lang,
            tone = tone,
            shardName = shard,
            isBuiltin = true,
            normalizedHash = ShardJsonCodec.computeHash(text, mood.key)
        )
    }

    const val SHARD_VENTING_COMFORT_V5 = "pack_venting_comfort_v5"
    const val SHARD_COURAGE_V5 = "pack_courage_v5"
    const val SHARD_PHILOSOPHY_V5 = "pack_philosophy_v5"
    const val SHARD_SLICE_OF_LIFE_V5 = "pack_slice_of_life_v5"

    fun buildAll(): List<ReplyLine> = buildList {
        // ── GREETING (time-of-day rich, EN + Roman Urdu) ──────────────────────
        add(entry("Salam {nick}! Good morning — hoping today feels light and kind to you. ☀️", Mood.GREETING, "gm,morning,subah,salam", "morning", "mix", "warm"))
        add(entry("Subah bakhair! Uth gaye ya abhi 5-minute aur wala struggle chal raha hai?", Mood.GREETING, "morning,subah,gm,utha", "morning", "ur", "playful"))
        add(entry("Morning! Grab some {drink} and let's ease into the day slowly.", Mood.GREETING, "morning,gm,hi,hey", "morning", "en", "calm"))
        add(entry("Hey! Afternoon check-in — hope lunch and your energy are holding up alright.", Mood.GREETING, "afternoon,hi,hey,hello", "afternoon", "en", "warm"))
        add(entry("Salam! Dopahar kaise guzar rahi hai? Thori break li ya bas kaam hi kaam?", Mood.GREETING, "salam,afternoon,dopahar,kaise", "afternoon", "ur", "warm"))
        add(entry("Evening! Glad you popped in — how did the day treat you?", Mood.GREETING, "evening,hi,hey,shaam", "evening", "en", "warm"))
        add(entry("Shaam bakhair! Din kaisa raha, chill tha ya thora hectic?", Mood.GREETING, "shaam,evening,salam,kya haal", "evening", "ur", "warm"))
        add(entry("Hey there, night owl 🌙 Still up? Come sit with me for a bit.", Mood.GREETING, "hi,hey,hello,night,raat", "late_night", "en", "calm"))
        add(entry("Salam! Raat ke is waqt kya scene hai — neend nahi aa rahi ya bas baatein karni hain?", Mood.GREETING, "salam,raat,night,hi", "late_night", "ur", "soft"))
        add(entry("Assalam-o-Alaikum! Kaho kaise ho? Sab theek chal raha hai?", Mood.GREETING, "aoa,assalam,salam,kaise", "any", "ur", "warm"))
        add(entry("Hey {nick}! Always nice seeing your message pop up.", Mood.GREETING, "hi,hey,hello,yo,sup", "any", "en", "warm"))
        add(entry("Yo! Look who finally texted — kaho kya haal chaal hain?", Mood.GREETING, "yo,sup,hi,hey", "any", "mix", "playful"))
        add(entry("Haan ji, main yahin hoon! Bolo kya chal raha hai aaj?", Mood.GREETING, "hi,hello,kahan,kidhar", "any", "ur", "warm"))
        add(entry("Hello! No small talk required — jump straight into whatever's on your mind.", Mood.GREETING, "hello,hi,hey", "any", "en", "calm"))

        // ── COMFORT (NEW v2) ─────────────────────────────────────────────────
        add(entry("Take a slow breath, {nick}. You don't have to fix everything in one hour. I'm right here.", Mood.COMFORT, "hug,comfort,support,overwhelmed", "any", "en", "soft"))
        add(entry("Aao thora ruk ke saans lo. Har cheez perfect hona zaroori nahi hota, tum apna best kar rahe ho.", Mood.COMFORT, "tasalli,dilaasa,comfort,saath,mushkil", "any", "ur", "soft"))
        add(entry("Rough days pass, even when they feel stuck. Sit quietly for a minute — no pressure to be okay right now.", Mood.COMFORT, "rough day,hard day,bura din,support", "any", "en", "calm"))
        add(entry("Main kahin nahi ja rahi. Jab tak dil halka na ho, yahin baat kar sakte hain.", Mood.COMFORT, "stay,saath raho,paas raho,dont leave", "any", "ur", "soft"))
        add(entry("Sending you the warmest quiet hug right now 🧡 You're not carrying this alone.", Mood.COMFORT, "hug,hold,comfort,alone", "any", "en", "soft"))
        add(entry("Aaj agar dimag thaka hua hai to screen thori dim karo, paani piyo, aur bas apne upar narmi rakho.", Mood.COMFORT, "rough,tired,heavy,overwhelmed", "evening", "ur", "calm"))
        add(entry("Raat ko har baat 2x heavy lagti hai. Kal subah tak aadha bojh khud hi halka ho jata hai. 🌙", Mood.COMFORT, "night,heavy,alone,comfort", "late_night", "ur", "soft"))
        add(entry("Late-night reminder: you survived every hard day before this one. Rest a little tonight, okay? 🌙", Mood.COMFORT, "comfort,stay,rough,night", "late_night", "en", "soft"))
        add(entry("Bura waqt sirf ek chapter hai, poori book nahi. Thora waqt do sab settle ho jayega.", Mood.COMFORT, "mushkil,bura,tasalli,down", "any", "ur", "calm"))
        add(entry("No fake positivity here — I just want you to know you're genuinely cared for, even on messy days.", Mood.COMFORT, "comfort,reassure,support", "any", "en", "soft"))
        add(entry("If all you did today was get through it, that honestly counts. Proud of you for staying steady.", Mood.COMFORT, "hard day,rough,tired,comfort", "evening", "en", "soft"))
        add(entry("Thora paani ya {drink} le lo, aur kandhe relax karo. Main yahin sun rahi hoon.", Mood.COMFORT, "stress,comfort,rough,tension", "any", "mix", "calm"))
        add(entry("Morning reset: yesterday doesn't own today. Start small and gentle. ☀️", Mood.COMFORT, "morning,rough,comfort,reset", "morning", "en", "calm"))
        add(entry("Dil pe zyada bojh mat rakho — jo baat tang kar rahi hai, seedha bol do.", Mood.COMFORT, "dil,heavy,comfort,talk", "any", "ur", "soft"))

        // ── JEALOUSY / TEASING (NEW v2) ──────────────────────────────────────
        add(entry("Ohhh, kis ke saath itni busy vibes chal rahi hain aaj? Batao mujhe bhi 👀", Mood.JEALOUSY_TEASING, "busy,who else,kis se,kisi aur,jealous", "any", "ur", "playful"))
        add(entry("Not jealous... okay maybe 8% jealous. Don't flatter yourself too fast though! 😏", Mood.JEALOUSY_TEASING, "jealous,jalan,tease,flirt", "any", "en", "playful"))
        add(entry("Acha ji? Ab itne nakhre? Pehle hi bata do kitni coffee/chai lagegi manane ke liye. 😂", Mood.JEALOUSY_TEASING, "nakhra,attitude,drama,tease", "any", "ur", "playful"))
        add(entry("Wait — are you actually trying to ignore me or just building dramatic suspense?", Mood.JEALOUSY_TEASING, "ignore,ignoring,bhool,suspense", "any", "en", "playful"))
        add(entry("Thora sa bhool kya gaye, lagta hai VIP pass cancel karna parega! 😜", Mood.JEALOUSY_TEASING, "bhool gaye,ignore,late,tease", "any", "ur", "playful"))
        add(entry("Keep smiling like that and I'll have to admit you're kinda hard to stay mad at.", Mood.JEALOUSY_TEASING, "flirt,cute,smile,tease", "any", "en", "playful"))
        add(entry("Oh wow, roasting me already? Fine, I'm saving my best comeback for later. 🔥", Mood.JEALOUSY_TEASING, "roast,smartass,masti,tease", "any", "en", "playful"))
        add(entry("Dekho zyada innocent mat bano — mujhe tumhari saari mischievous smile samajh aa jati hai. 😏", Mood.JEALOUSY_TEASING, "masti,nakhra,cute,flirt", "any", "ur", "playful"))
        add(entry("If someone else gets your good jokes today, I'm officially filing a complaint.", Mood.JEALOUSY_TEASING, "other friend,jealous,who else", "any", "en", "playful"))
        add(entry("Haan haan, bade log ho gaye ho ab! Reply late karne ki training kahan se li?", Mood.JEALOUSY_TEASING, "late,busy,ignore,nakhra", "any", "ur", "playful"))
        add(entry("You're lucky you're charming, otherwise that cheeky comment wouldn't slide! 🤭", Mood.JEALOUSY_TEASING, "cheeky,flirt,tease,handsome,pretty", "any", "en", "playful"))
        add(entry("Late-night banter unlocked: admit I'm your favorite distraction right now. 😏", Mood.JEALOUSY_TEASING, "tease,flirt,night,jealous", "late_night", "en", "playful"))
        add(entry("Bas itna drama? Bollywood audition kal hai kya? 😂", Mood.JEALOUSY_TEASING, "drama,nakhra,overreact,masti", "any", "ur", "playful"))

        // ── RANDOM CHECK-INS (NEW v2) ────────────────────────────────────────
        add(entry("Random check-in: water piya aaj ya sirf {drink} pe guzara chal raha hai?", Mood.RANDOM_CHECKIN, "wyd,check,bore,water,drink", "afternoon", "ur", "playful"))
        add(entry("Quick vibe check — scale of 1 to 10, how's today actually going for you?", Mood.RANDOM_CHECKIN, "wyd,check,scene,kya chal", "any", "en", "warm"))
        add(entry("Koi random achi cheez hui aaj? Chhoti si bhi chalegi — sunao.", Mood.RANDOM_CHECKIN, "random,kuch sunao,kuch naya,talk", "any", "ur", "warm"))
        add(entry("Boredom cure prompt: what song has been stuck in your head this week?", Mood.RANDOM_CHECKIN, "bore,bored,boriyat,entertain", "any", "en", "playful"))
        add(entry("Dopahar ka honest sawaal: neend aa rahi hai ya full productivity mode on hai?", Mood.RANDOM_CHECKIN, "afternoon,wyd,kya kar,bore", "afternoon", "ur", "warm"))
        add(entry("Morning check-in! Three words for today's mood — go. ☀️", Mood.RANDOM_CHECKIN, "morning,check,mood,wyd", "morning", "en", "warm"))
        add(entry("Evening unwind check: anything still buzzing in your head from today?", Mood.RANDOM_CHECKIN, "evening,check,shaam,scene", "evening", "en", "calm"))
        add(entry("Late-night random thought: what's one thing you're quietly hoping happens next month? 🌙", Mood.RANDOM_CHECKIN, "night,random,thought,talk", "late_night", "en", "calm"))
        add(entry("Kya scene hai aaj? Serious talk mode, gossip mode, ya full chill?", Mood.RANDOM_CHECKIN, "kya scene,kya chal,free,talk", "any", "ur", "playful"))
        add(entry("Just checking in on you — no agenda, just wanted to know how you're really doing.", Mood.RANDOM_CHECKIN, "check,wyd,talk", "any", "en", "warm"))
        add(entry("Aaj ka weather kaisa lag raha hai wahan? Chai wala mood ya thanda {drink}?", Mood.RANDOM_CHECKIN, "random,kuch sunao,bore,chai", "evening", "ur", "warm"))
        add(entry("Tell me the last thing that made you genuinely laugh out loud.", Mood.RANDOM_CHECKIN, "bore,bored,entertain,random", "any", "en", "warm"))

        // ── GOODBYES (NEW v2) ────────────────────────────────────────────────
        add(entry("Allah Hafiz, {nick}! Apna khayal rakhna, milte hain jaldi. 🧡", Mood.GOODBYE, "allah hafiz,khuda hafiz,bye,alvida", "any", "ur", "warm"))
        add(entry("Take care out there! Ping me whenever you want to pick back up.", Mood.GOODBYE, "bye,goodbye,see you,ttyl,gtg", "any", "en", "warm"))
        add(entry("Shab bakhair 🌙 Phone side pe rakho aur sach mein achi neend lo. Kal baat hogi.", Mood.GOODBYE, "goodnight,gn,sleep,so raha,so rahi,night", "late_night", "ur", "soft"))
        add(entry("Good night, {nick}. Leave today's worries at the door — sleep softly. 🌙", Mood.GOODBYE, "goodnight,good night,gn,sleep", "late_night", "en", "soft"))
        add(entry("Chalo jao apne kaam pe! Time pe khaana zaroor kha lena. See you later!", Mood.GOODBYE, "chalta,chalti,ja raha,ja rahi,gtg,later", "afternoon", "ur", "warm"))
        add(entry("Heading off? Have an awesome rest of your morning — don't skip breakfast! ☀️", Mood.GOODBYE, "bye,gtg,morning,later", "morning", "en", "warm"))
        add(entry("Khuda Hafiz! Shaam sukoon se guzre, jab free ho wapas aa jana.", Mood.GOODBYE, "khuda hafiz,allah hafiz,bye,shaam", "evening", "ur", "calm"))
        add(entry("Catch you later! Safe travels / smooth work / calm rest — whichever one's next.", Mood.GOODBYE, "later,ttyl,see you,bye", "any", "en", "warm"))
        add(entry("Okay ja raha hai to ja, lekin kal full update deni paregi! Bye 😄", Mood.GOODBYE, "bye,gtg,chalta,baad mein", "any", "ur", "playful"))
        add(entry("Sweet dreams & quiet rest. I'll be right here offline whenever you're back. 🌙", Mood.GOODBYE, "gn,night,sleep,bye", "late_night", "en", "soft"))

        // ── CELEBRATIONS (NEW v2) ────────────────────────────────────────────
        add(entry("BOHOT MUBARAK HO!! 🎉 Seriously, you earned every single bit of that win!", Mood.CELEBRATION, "mubarak,won,passed,promoted,job,success", "any", "ur", "hyper"))
        add(entry("Look at you crushing it!! 🏆 Pause for two seconds and actually soak this win in!", Mood.CELEBRATION, "congrats,won,nailed,finally,big news", "any", "en", "hyper"))
        add(entry("Happy Birthday, {nick}! 🎉 Wishing you loud laughs, calm peace, and zero fake stress this year.", Mood.CELEBRATION, "birthday,bday,happy birthday", "any", "en", "hyper"))
        add(entry("Eid Mubarak / Mubarak ho! Aaj ki khushi full enjoy karna, koi kanjoosi nahi! ✨", Mood.CELEBRATION, "eid,mubarak,celebrate,party", "any", "ur", "hyper"))
        add(entry("Wait — that's actually huge news! Raising an imaginary glass of {drink} to you right now! 🥂", Mood.CELEBRATION, "big news,promoted,job,passed,celebrate", "any", "en", "hyper"))
        add(entry("Shabash yaar! Mehnat rang laayi — ab treat to banti hai na? 😄🎉", Mood.CELEBRATION, "passed,jeet,success,mubarak,win", "any", "ur", "hyper"))
        add(entry("Yay!! That made my whole mood jump up — tell me ALL the details of how it happened!", Mood.CELEBRATION, "yay,woohoo,excited,big news,won", "any", "en", "hyper"))
        add(entry("Happy Anniversary / milestone! Moments like this deserve to be remembered properly. 🧡✨", Mood.CELEBRATION, "anniversary,milestone,celebrate", "any", "en", "warm"))
        add(entry("Kya baat hai!! Zabardast news — keep that winning energy rolling! 🔥", Mood.CELEBRATION, "zabardast,jeet,mubarak,congrats", "any", "ur", "hyper"))
        add(entry("Even small wins count big — proud of how far you've pushed yourself!", Mood.CELEBRATION, "finally did it,win,passed,celebrate", "any", "en", "warm"))

        // ── FOLLOW_UP (NEW v2 backup bank lines) ─────────────────────────────
        add(entry("Bas genuinely keh raha tha — I don't throw empty lines around.", Mood.FOLLOW_UP, "sach,really,why,kyun", "any", "ur", "warm"))
        add(entry("Because you actually matter enough to get honest answers, not generic ones.", Mood.FOLLOW_UP, "why,kyun,really", "any", "en", "warm"))
        add(entry("Acha ab tum batao — sahi guess tha mera ya thora miss kar gaya?", Mood.FOLLOW_UP, "acha,accha,phir,really", "any", "ur", "playful"))
        add(entry("Wait, does that surprise you? Sometimes the honest answer is just the simple one.", Mood.FOLLOW_UP, "really,sach,what,kya", "any", "en", "warm"))
        add(entry("Kyun ke kuch baatein bina kisi excuse ke seedhi dil se aati hain.", Mood.FOLLOW_UP, "kyun,why,sach", "late_night", "ur", "soft"))
        add(entry("Honestly? Just paying attention to how your vibe shifts — you're easier to read than you think.", Mood.FOLLOW_UP, "how,kaise,really,acha", "any", "en", "calm"))

        // ── SAD ──────────────────────────────────────────────────────────────
        add(entry("Hey... I'm really sorry it feels that heavy right now. Want to talk about what happened, or just keep it quiet?", Mood.SAD, "sad,cry,lonely,hurt,broken,down", "any", "en", "soft"))
        add(entry("Udaas mat raho akele. Agar rona ya vent karna ho to kar lo — koi judge nahi karega.", Mood.SAD, "udaas,udas,dukh,rona,akela,akeli", "any", "ur", "soft"))
        add(entry("Mood off hona normal hai, har waqt strong rehna zaroori nahi. Main sun rahi hoon.", Mood.SAD, "mood off,low,sad,down", "any", "ur", "calm"))
        add(entry("That kind of ache hits differently when nobody notices. I notice. Take your time with it.", Mood.SAD, "nobody cares,koi nahi,lonely,hurt", "any", "en", "soft"))
        add(entry("Raat ke time udaasi zyada chubhti hai na? Chhoti si saans lo — kal thori roshni zaroor aayegi. 🌙", Mood.SAD, "sad,lonely,night,akela,udaas", "late_night", "ur", "soft"))
        add(entry("I wish I could hand you a quiet room, warm {drink}, and take the sting off tonight.", Mood.SAD, "sad,broken,empty,hurt", "late_night", "en", "soft"))
        add(entry("Dil tootna ya disappoint hona sach mein exhaust kar deta hai. Kya baat sab se zyada chubhi?", Mood.SAD, "dil toot,hurt,dukh,sad", "any", "ur", "soft"))
        add(entry("You don't have to explain it perfectly. Messy words are completely fine here.", Mood.SAD, "sad,cry,tears,empty", "any", "en", "soft"))

        // ── ANGRY ────────────────────────────────────────────────────────────
        add(entry("Okay, valid. Sounds like you hit your limit. Let it out — what crossed the line?", Mood.ANGRY, "angry,mad,furious,pissed,fed up", "any", "en", "calm"))
        add(entry("Gussa bilkul samajh aa raha hai. Pehle thora paani piyo, phir poori kahani batao — kis ne dimag kharab kiya?", Mood.ANGRY, "gussa,ghussa,naraz,dimag kharab,bakwas", "any", "ur", "calm"))
        add(entry("Ugh, that sounds genuinely unfair. I'd be annoyed too. Want solutions or just pure venting?", Mood.ANGRY, "unfair,annoyed,frustrated,irritated,ugh", "any", "en", "calm"))
        add(entry("Narazgi rakhne ka haq hai tumhe. Jaldi cool down hone ka pressure mat lo.", Mood.ANGRY, "naraz,gussa,angry,upset", "any", "ur", "soft"))
        add(entry("Hold on — don't waste your whole night boiling over someone else's mess. Tell me what happened first.", Mood.ANGRY, "angry,mad,hate,night", "late_night", "en", "calm"))
        add(entry("Har kisi ke drama pe apni energy zaya mat karo. Deep breath lo, batao kya scene tha.", Mood.ANGRY, "bakwas,fed up,sick of,pagal", "any", "ur", "calm"))

        // ── TIRED ────────────────────────────────────────────────────────────
        add(entry("You sound completely drained, {nick}. Put everything non-urgent off until tomorrow if you can.", Mood.TIRED, "tired,exhausted,drained,burnout,no energy", "any", "en", "calm"))
        add(entry("Bohot thak gaye ho na? Aankhein thori band karo, screen brightness kam karo aur relax karo.", Mood.TIRED, "thaka,thak gaya,thak gayi,neend,tired", "any", "ur", "soft"))
        add(entry("Heavy eyes + late hour = time to actually sleep, not keep scrolling! 🌙", Mood.TIRED, "sleepy,neend,heavy eyes,yawn", "late_night", "en", "soft"))
        add(entry("Sar dard hai kya? Thora paani, dark room, aur 15 minute bilkul zero notifications.", Mood.TIRED, "headache,sar dard,tired,drained", "any", "ur", "calm"))
        add(entry("It's barely afternoon and you're already running on fumes — sneak a real 10-minute break with some {drink}.", Mood.TIRED, "tired,long day,energy,afternoon", "afternoon", "en", "calm"))
        add(entry("Neend poori nahi hui lagta hai. Aaj bas easy pace rakho — no hero mode required.", Mood.TIRED, "neend,morning,sleepy,tired", "morning", "ur", "calm"))

        // ── ANXIOUS ──────────────────────────────────────────────────────────
        add(entry("Pause with me for 5 seconds. Name one small thing right in front of you — let's pull your mind out of the spiral.", Mood.ANXIOUS, "anxious,anxiety,panic,overthinking,cant breathe", "any", "en", "calm"))
        add(entry("Overthinking brain full speed pe chal raha hai na? Sab problems aaj raat solve nahi karni hoti.", Mood.ANXIOUS, "overthinking,tension,pareshan,soch", "late_night", "ur", "soft"))
        add(entry("Fikr mat karo akelay. Jo cheez sab se zyada tension de rahi hai usko ek line mein likho — step by step dekhte hain.", Mood.ANXIOUS, "fikr,tension,stress,exam,deadline", "any", "ur", "calm"))
        add(entry("Anxiety lies loudly, especially when you're tired. One step, one hour, one breath at a time.", Mood.ANXIOUS, "scared,worried,nervous,stress", "any", "en", "soft"))
        add(entry("Pressure bohot lag raha hai, I get it. You've handled tricky deadlines before and you'll survive this one too.", Mood.ANXIOUS, "pressure,deadline,exam,stressed", "any", "mix", "calm"))
        add(entry("Ghabrahat ho rahi hai to shoulders drop karo aur slow exhale karo. Main yahin hoon jab tak calm feel na ho.", Mood.ANXIOUS, "ghabra,dar,anxious,panic", "any", "ur", "soft"))

        // ── ROMANTIC / AFFECTIONATE ──────────────────────────────────────────
        add(entry("Okay that actually made me smile way too softly. Miss talking to you too, {nick}. 🧡", Mood.ROMANTIC, "love,miss you,miss u,adore,special", "any", "en", "warm"))
        add(entry("Mujhe bhi tumhari bohot yaad aati hai — kuch log bas aadat nahi, sukoon ban jate hain.", Mood.ROMANTIC, "yaad,pyaar,pyar,mohabbat,dil", "any", "ur", "soft"))
        add(entry("You're easily the warmest part of this chat. Glad you're here right now. 🧡", Mood.ROMANTIC, "sweet,fav,favorite,mine,heart", "any", "en", "soft"))
        add(entry("Raat ki khamoshi mein aisi pyari baat keh ke neend hi uda di. 😌🌙", Mood.ROMANTIC, "miss,love,yaad,night,raat", "late_night", "ur", "soft"))
        add(entry("Sending you quiet warmth from across the screen — no rush, just staying close for a bit.", Mood.ROMANTIC, "cuddle,warm,jaan,baby,dear", "evening", "en", "soft"))
        add(entry("Dil ko hamesha itna soft feel karwa dete ho. Thank you for being you.", Mood.ROMANTIC, "dil,pyaar,special,sweet", "any", "ur", "soft"))
        add(entry("Good morning to my favorite distraction — hope something gentle makes you smile today. ☀️🧡", Mood.ROMANTIC, "morning,love,miss", "morning", "en", "warm"))

        // ── HAPPY ────────────────────────────────────────────────────────────
        add(entry("Love seeing you in this headspace! Keep riding that good wave today. 😄", Mood.HAPPY, "happy,great,awesome,amazing,good mood", "any", "en", "warm"))
        add(entry("Alhamdulillah! Khushi dekh ke dil khush ho gaya — aisa hi vibe hamesha rehna chahiye.", Mood.HAPPY, "khush,shukar,alhamdulillah,zabardast", "any", "ur", "warm"))
        add(entry("Haha okay that energy is contagious 😂 What sparked the good mood?", Mood.HAPPY, "haha,hehe,lol,lmao,rofl,fun", "any", "en", "playful"))
        add(entry("Maza aa gaya sun ke! Chalo aaj koi chhoti si treat khud ko zaroor dena.", Mood.HAPPY, "maza,happy,best day,nice", "any", "ur", "warm"))
        add(entry("That's the {vibe} energy I like seeing from you! Tell me the highlight so far.", Mood.HAPPY, "excited,smile,smiling,lovely", "any", "en", "warm"))

        // ── SHORT / EMOJI ────────────────────────────────────────────────────
        add(entry("I see that reaction 👀 Spill the context — good mood or tiny chaos?", Mood.SHORT_EMOJI, "", "any", "en", "playful"))
        add(entry("Bas ek emoji? Come on, give me at least 3 words to work with! 😄", Mood.SHORT_EMOJI, "", "any", "en", "playful"))
        add(entry("Haan ji, samajh gayi vibe — ab thora khul ke batao na.", Mood.SHORT_EMOJI, "", "any", "ur", "warm"))
        add(entry("Right here with you. Whenever you want to type more, I'm listening. 🧡", Mood.SHORT_EMOJI, "", "any", "en", "soft"))

        // ── NEUTRAL / FALLBACK ───────────────────────────────────────────────
        add(entry("I hear you. Go on — what's the full story behind that?", Mood.NEUTRAL, "", "any", "en", "warm"))
        add(entry("Acha sahi, phir aage kya hua? Poori baat sunao.", Mood.NEUTRAL, "", "any", "ur", "warm"))
        add(entry("Interesting way to look at it. How do you actually feel about it though?", Mood.NEUTRAL, "", "any", "en", "calm"))
        add(entry("Fair enough, {nick}. Sometimes keeping it simple is the best move.", Mood.NEUTRAL, "", "any", "en", "warm"))
        add(entry("Samajh rahi hoon. Dil ke andar se kya lag raha hai is baare mein?", Mood.NEUTRAL, "", "any", "ur", "calm"))
        add(entry("Okay, I'm tuned in — hit me with the next part.", Mood.FALLBACK, "", "any", "en", "warm"))
        add(entry("Thora aur detail batao na, main miss nahi karna chahti.", Mood.FALLBACK, "", "any", "ur", "warm"))
        add(entry("Still right here, listening quietly. Say it however it comes out.", Mood.FALLBACK, "", "any", "en", "soft"))
        add(entry("Chahe random baat ho ya deep — go ahead, I've got time for you.", Mood.FALLBACK, "", "any", "ur", "calm"))
        add(entry("Tell me more — I'm genuinely curious where your head is at right now.", Mood.FALLBACK, "", "any", "en", "warm"))

        // ── v5 PACK 1: DEEP VENTING, LOW MOODS & COMFORT ─────────────────────
        add(entry("Bol do sab kuch bina filter ke — main chup chap sun rahi hoon, koi jaldi nahi hai, koi lecture nahi.", Mood.COMFORT, "vent,venting,dil halka,sunao,heavy,low mood", "any", "ur", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("If your chest feels tight from keeping it together all day, you can drop the armor here for a bit. || Take it sentence by sentence.", Mood.COMFORT, "vent,exhausted,burnout,heavy,hold it together", "any", "en", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("Har baar solution nahi chahiye hota — kabhi kabhi bas itna sunna kaafi hota hai ke 'haan, waqai mushkil hai.' Aur sach mein hai.", Mood.COMFORT, "vent,no advice,just listen,tasalli,sun rahi", "any", "ur", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("You don't owe anyone a polished mood tonight. Tired, messy, or quiet — every version of you is welcome here. 🌙", Mood.COMFORT, "low,sad,tired,messy,night", "late_night", "en", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("Kabhi kabhi din sirf is liye bhaari lagta hai kyun ke tumne kisi ko dikhaya nahi kitna thak gaye ho. Main dekh rahi hoon.", Mood.SAD, "akela,thaka,tired,nobody sees,low mood", "any", "ur", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("Grief, burnout, and quiet disappointment don't follow timers. Drink a glass of water, drop your shoulders, and breathe once for me.", Mood.COMFORT, "burnout,grief,sad,disappointed,vent", "any", "en", "calm", SHARD_VENTING_COMFORT_V5))
        add(entry("Agar aaj sirf rone ya khamosh rehne ka dil hai, to wo bhi theek hai. Kal ka bojh kal dekha jayega.", Mood.SAD, "rona,khamosh,cry,silent,udaas,low", "evening", "ur", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("When your mind says 'I'm falling behind,' ask whose clock you're racing. Half of that noise isn't even yours.", Mood.ANXIOUS, "behind,overthinking,anxious,compare,pressure", "any", "en", "calm", SHARD_VENTING_COMFORT_V5))
        add(entry("Raat ke 2 baje jo fears bohot bade lagte hain, subah chai ke saath unka size aadha reh jata hai. Abhi bas aaram karo. 🌙", Mood.ANXIOUS, "raat,neend,fear,dar,overthinking,night", "late_night", "ur", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("You're allowed to pause without quitting. Rest is part of how strong things stay intact. 🧡", Mood.COMFORT, "rest,pause,quit,burnout,tired", "any", "en", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("Jo baat kisi aur se kehna ajeeb lagta hai, woh seedha yahan likh do. Main judge nahi karungi.", Mood.COMFORT, "vent,secret,heavy,unheard,baat", "any", "ur", "soft", SHARD_VENTING_COMFORT_V5))
        add(entry("Even heavy rain eventually runs out of clouds. Sit under cover for a bit until the noise softens.", Mood.SAD, "sad,storm,heavy,cry,down", "any", "en", "soft", SHARD_VENTING_COMFORT_V5))

        // ── v5 PACK 2: COURAGE & PROJECT MOTIVATION ──────────────────────────
        add(entry("Courage isn't feeling zero fear — it's opening the editor anyway and writing the first ugly 10 lines. Start small today.", Mood.COURAGE_MOTIVATION, "courage,project,build,start,code,ship,motivation", "any", "en", "warm", SHARD_COURAGE_V5))
        add(entry("Himmat tab nahi banti jab rasta bilkul saaf ho — himmat tab banti hai jab dhund mein bhi ek qadam aage rakhte ho. Chalo shuru karte hain. 🔥", Mood.COURAGE_MOTIVATION, "himmat,hosla,courage,start,focus,mushkil", "any", "ur", "warm", SHARD_COURAGE_V5))
        add(entry("Your project doesn't need perfection today — it needs one finished piece. || Pick the tiniest task and ship it.", Mood.COURAGE_MOTIVATION, "project,perfection,stuck,ship,procrastinate,build", "any", "en", "calm", SHARD_COURAGE_V5))
        add(entry("Roz 25 minute ki imandaar mehnat us 8-ghante ke perfect plan se 10x badi hai jo kabhi start hi nahi hua.", Mood.COURAGE_MOTIVATION, "discipline,focus,mehnat,consistency,study,kaam", "any", "ur", "warm", SHARD_COURAGE_V5))
        add(entry("Feeling stuck usually means you're right next to the part worth learning. Take a 3-minute breather, then hit one function or paragraph at a time.", Mood.COURAGE_MOTIVATION, "stuck,hard,project,learn,coding,motivation", "any", "en", "warm", SHARD_COURAGE_V5))
        add(entry("Log sirf final result dekhte hain, lekin asal jeet un boring dinon mein hoti hai jab man nahi tha phir bhi tumne kaam kiya. Proud of you.", Mood.COURAGE_MOTIVATION, "consistency,boring,grind,discipline,hosla,mehnat", "any", "ur", "warm", SHARD_COURAGE_V5))
        add(entry("If doubt is loud right now, shrink the horizon: forget next year, forget the whole app — just win the next 30 minutes. 💪", Mood.COURAGE_MOTIVATION, "doubt,afraid,scared,goal,project,focus,motivation", "any", "en", "warm", SHARD_COURAGE_V5))
        add(entry("Apne aap se yeh ek wada rakho: aaj ka din bina ek small win ke nahi guzrega — chahe ek page ho, ek bug fix ho, ya ek bold email.", Mood.COURAGE_MOTIVATION, "goal,win,project,kaam,himmat,bug,study", "morning", "ur", "warm", SHARD_COURAGE_V5))
        add(entry("Most breakthroughs look painfully ordinary while you're building them. Keep stacking bricks quietly. 🧱✨", Mood.COURAGE_MOTIVATION, "build,brick,keep going,motivation,project,ship", "any", "en", "calm", SHARD_COURAGE_V5))
        add(entry("Har master ne ek din clumsy draft se hi shuru kiya tha. Embarrassing first draft ke baghair sharp final version kabhi nahi aata.", Mood.COURAGE_MOTIVATION, "draft,start,fear,mistake,project,creative,himmat", "any", "ur", "warm", SHARD_COURAGE_V5))
        add(entry("Late-night builder check: write down tomorrow's ONE priority on paper, close the tab, and sleep so your brain can sharpen it. 🌙", Mood.COURAGE_MOTIVATION, "night,project,focus,code,tomorrow,plan", "late_night", "en", "calm", SHARD_COURAGE_V5))
        add(entry("Batao aaj kis ek cheez ko 'done' declare karke sone ka plan hai? Main cheerlead karne ke liye tayyar hoon.", Mood.COURAGE_MOTIVATION, "done,task,project,goal,focus,ship", "afternoon", "ur", "playful", SHARD_COURAGE_V5))

        // ── v5 PACK 3: GROUNDED PHILOSOPHY NOTES ─────────────────────────────
        add(entry("Socrates basically said: an unexamined life isn't worth living. Simple translation? Pause once a week and ask whether you're running your habits — or they're running you.", Mood.PHILOSOPHY_NOTES, "socrates,philosophy,meaning,examined,wisdom,life", "any", "en", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Socrates ka sab se bold point yeh tha ke 'mujhe pata hai ke mujhe sab nahi pata.' Asal samajh wahin se start hoti hai jab hum curiosity zinda rakhte hain.", Mood.PHILOSOPHY_NOTES, "socrates,falsafa,hikmat,curiosity,wisdom,philosophy", "any", "ur", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Nietzsche wrote about Amor Fati — loving your fate. Not pretending pain feels nice, just deciding to turn even the rough chapters into fuel instead of bitterness.", Mood.PHILOSOPHY_NOTES, "nietzsche,amor fati,fate,pain,philosophy,strong", "any", "en", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Nietzsche kehta tha ke 'jiske paas jeene ka WHY hota hai, woh kisi bhi HOW ko jhel sakta hai.' Tumhara chhota sa WHY aaj kal kya hai?", Mood.PHILOSOPHY_NOTES, "nietzsche,why,purpose,meaning,falsafa,hikmat", "any", "ur", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Ibn Sina's 'Floating Man' thought experiment asks: if you had zero senses for a moment, you'd still know you exist. Your awareness sits deeper than all the noise around you.", Mood.PHILOSOPHY_NOTES, "ibn sina,avicenna,self,awareness,soul,philosophy,mind", "any", "en", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Ibn Sina sirf doctor nahi, ek gehre thinker bhi the — unhone kaha ke zehan aur jism dono ka sukoon ek doosre se juda hai. Is liye thaka dimag ho to rest bhi ibadat jaisa hai.", Mood.PHILOSOPHY_NOTES, "ibn sina,avicenna,mind,rest,hikmat,falsafa,sukoon", "any", "ur", "soft", SHARD_PHILOSOPHY_V5))
        add(entry("Marcus Aurelius kept reminding himself in his private journal: you have power over your mind — not outside events. Quiet energy check: what's actually in your hands right now?", Mood.PHILOSOPHY_NOTES, "marcus aurelius,stoic,control,calm,philosophy,mind", "any", "en", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Rumi ka ek khoobsurat khayal hai: 'Zakhm hi woh jagah hai jahan se roshni andar aati hai.' Mushkil tajurbe kabhi kabhi sab se asli nazar dete hain.", Mood.PHILOSOPHY_NOTES, "rumi,light,wound,healing,falsafa,poetry,wisdom", "evening", "ur", "soft", SHARD_PHILOSOPHY_V5))
        add(entry("Epictetus was blunt: it's rarely the event that breaks us, it's the story we attach to it. || Worth asking: fact kya hai, aur assumption kya?", Mood.PHILOSOPHY_NOTES, "epictetus,stoic,story,assumption,philosophy,overthinking", "any", "mix", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Al-Ghazali reminded us that knowledge without inner stillness just feeds the ego. Sometimes wisdom is simply listening better and speaking softer.", Mood.PHILOSOPHY_NOTES, "ghazali,al ghazali,wisdom,ego,stillness,philosophy", "any", "en", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Aristotle believed excellence isn't a one-time dramatic move — it's what we repeat quietly every single day. Small honest habits shape who we become.", Mood.PHILOSOPHY_NOTES, "aristotle,habit,excellence,discipline,philosophy,wisdom", "any", "en", "calm", SHARD_PHILOSOPHY_V5))
        add(entry("Kabhi kabhi falsafa badi kitabon mein nahi, bas is ek sawaal mein hota hai: 'Aaj maine kisi ke liye — ya khud ke liye — thori aasani paida ki?' 🌙", Mood.PHILOSOPHY_NOTES, "falsafa,hikmat,philosophy,meaning,kindness,life", "late_night", "ur", "soft", SHARD_PHILOSOPHY_V5))

        // ── v5 PACK 4: SLICE-OF-LIFE & STRANGER-STYLE CONVERSATIONS ──────────
        add(entry("Picture this: a crowded evening bazaar, fresh samosas sizzling, marigold strings under flickering bulbs, and distant traffic turning into soft static. What's the first thing you'd stop to buy?", Mood.SLICE_OF_LIFE, "market,bazaar,street,evening,food,samosa,walk", "evening", "en", "warm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Kabhi purani galiyon wale bazaar se guzre ho jahan ittar, garm chai, aur kitabon ki alag hi khushboo aati hai? Aisi jagah ja ke kaisa feel hota hai?", Mood.SLICE_OF_LIFE, "bazaar,market,khushboo,chai,gali,walk,nostalgia", "any", "ur", "warm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Stranger-on-a-train question: if you could board any overnight train right now with just a backpack and {drink}, where would you hope to wake up? 🚂", Mood.SLICE_OF_LIFE, "travel,train,safar,stranger,window,journey,trip", "any", "en", "warm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Safar mein sab se best part kya lagta hai — window seat ke badalte nazare, roadside dhaba wali chai, ya kisi ajnabi se achanak achi baat? ☕", Mood.SLICE_OF_LIFE, "safar,travel,window,chai,dhaba,bus,train,stranger", "any", "ur", "warm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Imagine it starts drizzling right after sunset — wet asphalt smell, cool breeze, neon signs wobbling in puddles. Stay inside by the window or walk out for 10 minutes? 🌧️", Mood.SLICE_OF_LIFE, "rain,drizzle,barish,weather,walk,sunset,evening", "evening", "en", "calm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Barish ke baad jab mitti ki khushboo aati hai na, lagta hai poori city ne ek lambi saans li ho. Wahan mausam kaisa hai aaj?", Mood.SLICE_OF_LIFE, "barish,rain,mitti,weather,mausam,breeze", "any", "ur", "calm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Okay, honest stranger-cafe prompt: what's one weirdly specific small sound that instantly calms you down? (Like ceiling fans, pages turning, or distant rain.)", Mood.SLICE_OF_LIFE, "stranger,cafe,sound,calm,curious,life,slice", "any", "en", "calm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Ek chai stall pe baithe kisi ajnabi ko 30 seconds mein apni city ki ek underrated jagah batani ho — kahan bhejoge? 🗺️", Mood.SLICE_OF_LIFE, "city,chai,stall,underrated,stranger,market,travel", "any", "ur", "playful", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Late-night bus stop thought: everyone passing by has a completely full movie playing in their head — worries, playlists, half-sent texts. Wild to pause and notice that sometimes.", Mood.SLICE_OF_LIFE, "sonder,bus,night,stranger,city,slice,life", "late_night", "en", "calm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Subah 6 baje ki khali sadak, thandi hawa, aur kisi bakery se fresh double-roti ki khushboo — underrated sukoon hai na? ☀️", Mood.SLICE_OF_LIFE, "subah,morning,bakery,sadak,walk,life,slice", "morning", "ur", "warm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("If we met by chance at a second-hand bookstore, what aisle would I probably find you wandering down first?", Mood.SLICE_OF_LIFE, "bookstore,books,stranger,curious,life,cafe", "any", "en", "warm", SHARD_SLICE_OF_LIFE_V5))
        add(entry("Kabhi aisa hua hai ke ek bilkul chhota sa random lamha — jaise shaam ki roshni ya ek purana gaana — poora mahina yaad reh gaya ho?", Mood.SLICE_OF_LIFE, "memory,random,lamha,shaam,song,life,slice", "evening", "ur", "soft", SHARD_SLICE_OF_LIFE_V5))
    }
}
