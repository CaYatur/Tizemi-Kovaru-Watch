package com.cayadev.tizemikovaru

/** What the two say. Tizemi is bright and quick, Kovaru low and calm. Plain Kotlin, unit tested. */
enum class Say {
    SLEEP, DANCE, THROW, TEASE, CATCH, LOSE, MORNING, TWIN_TIME, STEAL, HELLO, POKE, LOVE, FLUNG, BONK,
    CHARGING, LOW_BATTERY, PAT, CONCERT, NIGHT_POKE, BREAK, MEET, MEET_ANSWER, HIDDEN
}

object Lines {
    private class L(val tr: List<String>, val en: List<String>)

    private fun l(tr: String, en: String) = L(tr.split('|'), en.split('|'))

    private val tizemi = mapOf(
        Say.SLEEP to l("Işıklar söndü ama şarkı bitmedi.|Uykum geldi...", "Lights out, but the song goes on.|So sleepy..."),
        Say.DANCE to l("Bu ritim benim! ♪|Hadi, sen de! ♫", "This beat is mine! ♪|Come on, you too! ♫"),
        Say.THROW to l("Mikrofonum!|Yakala!", "My mic!|Catch!"),
        Say.TEASE to l("Ver onu!|Mikrofonsuz olmaz!|Neredeyse yakaladım!", "Give it!|Not without my mic!|Almost got it!"),
        Say.CATCH to l("Yakaladım! ♪|Sahne benim! ♪", "Got it! ♪|The stage is mine! ♪"),
        Say.LOSE to l("Bir daha!|Hile yaptın!", "Again!|You cheated!"),
        Say.MORNING to l("Günaydın! ♪|Hazır mısın? Üç, iki, bir!", "Good morning! ♪|Ready? Three, two, one!"),
        Say.TWIN_TIME to l("%s! Dilek tut! ♪", "%s! Make a wish! ♪"),
        Say.STEAL to l("Saat bende!", "My clock now!"),
        Say.HELLO to l("Selam! ♪|Merhaba, ben Tizemi!|Bugün hangi şarkı?", "Hi! ♪|Hello, I'm Tizemi!|Which song today?"),
        Say.POKE to l("Hey!|Hihi!|Gıdıklandım!", "Hey!|Hehe!|That tickles!"),
        Say.LOVE to l("Yaşasın! ♥|Harikasın! ♥", "Yay! ♥|You're the best! ♥"),
        Say.FLUNG to l("Uçuyorum!|Vuuu!", "I'm flying!|Wheee!"),
        Say.BONK to l("Ayy!|Başım döndü!", "Ouch!|Dizzy!"),
        Say.CHARGING to l("Enerji geldi!", "Power's back!"),
        Say.LOW_BATTERY to l("Pil bitiyor!", "Battery's low!"),
        Say.PAT to l("Saçım bozulacak! ♥|Devam et! ♥", "Mind the hair! ♥|Keep going! ♥"),
        Say.CONCERT to l("Şşş, perde açılıyor!|Sahne benim evim! ♪", "Shh, the curtain rises!|The stage is my home! ♪"),
        Say.NIGHT_POKE to l("Beş dakika daha...|Mmm, provaya sonra...", "Five more minutes...|Mmm, rehearse later..."),
        Say.BREAK to l("Mola! Harikaydın!", "Break! You were great!"),
        Say.MEET to l("Kovaru, birlikte söyleyelim!|Kovaru! Çak!", "Kovaru, sing with me!|Kovaru! High five!"),
        Say.MEET_ANSWER to l("Hazırım!|Başla!", "I'm ready!|Go!"),
        Say.HIDDEN to l("Buradaydım!", "Here I was!")
    )
    private val kovaru = mapOf(
        Say.SLEEP to l("Gece uzun, müzik daha uzun.|Biraz dinleneyim...", "The night is long, music longer.|I'll rest a bit..."),
        Say.DANCE to l("Ritim bende. ♪|Güzel parça. ♫", "I've got the beat. ♪|Nice track. ♫"),
        Say.THROW to l("Plağım.|Tut bakalım.", "My record.|Catch this."),
        Say.TEASE to l("O plak çizilmesin.|Acelem yok.|Az kaldı...", "Don't scratch it.|I can wait.|So close..."),
        Say.CATCH to l("Tuttum. ♪|Güzel seri. ♪", "Got it. ♪|Nice run. ♪"),
        Say.LOSE to l("Güzel atıştı.|Bir tur daha?", "Good throw.|One more round?"),
        Say.MORNING to l("Günaydın.|Güne bir şarkıyla başla. ♪", "Good morning.|Start the day with a song. ♪"),
        Say.TWIN_TIME to l("%s. Dilek zamanı.", "%s. Time for a wish."),
        Say.STEAL to l("Bunu ödünç alıyorum.", "Borrowing this."),
        Say.HELLO to l("Selam. Ritim bende.|Bir tur daha var mısın?|Merhaba.", "Hey. I've got the beat.|One more round?|Hello."),
        Say.POKE to l("Hm?|Buradayım.|Acele etme.", "Hm?|I'm here.|No rush."),
        Say.LOVE to l("Eyvallah. ♥|Bunu sevdim. ♥", "Thanks. ♥|I like that. ♥"),
        Say.FLUNG to l("Yavaş!|Kabanım!", "Easy!|My coat!"),
        Say.BONK to l("Of...|Bu sayılmaz.", "Oof...|Doesn't count."),
        Say.CHARGING to l("Şarj başladı. İyi.", "Charging. Good."),
        Say.LOW_BATTERY to l("Pil azaldı.", "Battery's low."),
        Say.PAT to l("Tamam, devam et. ♥|Saçım... neyse. ♥", "Fine, go on. ♥|My hair... whatever. ♥"),
        Say.CONCERT to l("Hazır ol. Üç, iki, bir.|Işıkları aç. ♪", "Ready. Three, two, one.|Lights on. ♪"),
        Say.NIGHT_POKE to l("Sessiz ol, dinle...|Sabah konuşuruz...", "Quiet, listen...|Talk in the morning..."),
        Say.BREAK to l("Mola zamanı. İyi iş.", "Break time. Good work."),
        Say.MEET to l("Tizemi, sen önden git.|Tizemi. Çak.", "Tizemi, you lead.|Tizemi. High five."),
        Say.MEET_ANSWER to l("Ben arkadayım.|Ritim bende.", "I'm behind you.|I've got the beat."),
        Say.HIDDEN to l("Buradaydım.", "Here I was.")
    )

    fun all(hero: Hero, what: Say, turkish: Boolean): List<String> =
        (if (hero == Hero.TIZEMI) tizemi else kovaru).getValue(what).let { if (turkish) it.tr else it.en }

    val FORTUNES_TR = listOf(
        "Büyük şans: bugün sahne senin!", "İyi şans: sevdiğin bir şarkı seni bulacak.",
        "İyi şans: yeni bir şeye evet de.", "Küçük şans: kısa bir yürüyüş yap.",
        "Küçük şans: önce biraz su iç.", "Büyük şans: bugün bitir, olacak!",
        "İyi şans: biri seni düşünüyor.", "Küçük şans: gözlerini bir dakika dinlendir.",
        "İyi şans: ikinci deneme tutacak.", "Büyük şans: sıradaki fikrin iyi olan."
    )
    val FORTUNES_EN = listOf(
        "Great luck: the stage is yours today!", "Good luck: a song you love will find you.",
        "Good luck: say yes to one new thing.", "Small luck: take a short walk.",
        "Small luck: drink some water first.", "Great luck: finish it today, it will work!",
        "Good luck: someone is thinking of you.", "Small luck: rest your eyes for a minute.",
        "Good luck: the second try will do it.", "Great luck: your next idea is the good one."
    )
}
