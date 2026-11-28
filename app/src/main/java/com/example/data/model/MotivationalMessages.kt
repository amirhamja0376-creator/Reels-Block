package com.example.data.model

import kotlin.random.Random

data class MotivationalMessage(
    val id: Int,
    val bengaliText: String,
    val supportingText: String
)

object MotivationalMessages {

    val allMessages: List<MotivationalMessage> = listOf(
        MotivationalMessage(
            id = 0,
            bengaliText = "রিলস নয়, নিজের ভবিষ্যৎ গড়ার দিকে মনোযোগ দাও। ❤️",
            supportingText = "Focus on building your future, not endless scrolling."
        ),
        MotivationalMessage(
            id = 1,
            bengaliText = "তোমার মূল্যবান সময়টা বিনোদনে নয়, নিজের স্বপ্ন পূরণে ব্যয় করো।",
            supportingText = "Invest your precious time in fulfilling your dreams."
        ),
        MotivationalMessage(
            id = 2,
            bengaliText = "আজকের পড়াশোনাই আগামী দিনের সফলতা।",
            supportingText = "Today's dedicated study is tomorrow's success."
        ),
        MotivationalMessage(
            id = 3,
            bengaliText = "রিলস দেখলে সময় চলে যায়, কিন্তু পড়াশোনা করলে ভবিষ্যৎ তৈরি হয়।",
            supportingText = "Reels consume time; learning builds your future."
        ),
        MotivationalMessage(
            id = 4,
            bengaliText = "একটু থামো! তোমার লক্ষ্য কি এখনো মনে আছে?",
            supportingText = "Pause for a moment—do you still remember your goal?"
        ),
        MotivationalMessage(
            id = 5,
            bengaliText = "তুমি কি সফল হতে চাও, নাকি শুধু সময় কাটাতে চাও?",
            supportingText = "Choose meaningful progress over passing time."
        ),
        MotivationalMessage(
            id = 6,
            bengaliText = "প্রতিটি মিনিট গুরুত্বপূর্ণ। সময়কে কাজে লাগাও।",
            supportingText = "Every minute matters—make this moment count."
        ),
        MotivationalMessage(
            id = 7,
            bengaliText = "তোমার পরিবার তোমার সফলতার অপেক্ষায় আছে।",
            supportingText = "Make yourself and your family proud."
        ),
        MotivationalMessage(
            id = 8,
            bengaliText = "স্বপ্ন বড় হলে সময়ের মূল্য বুঝতে শেখো।",
            supportingText = "Big dreams demand disciplined time."
        ),
        MotivationalMessage(
            id = 9,
            bengaliText = "আজকের ছোট্ট পরিশ্রমই আগামী দিনের বড় অর্জন।",
            supportingText = "Small efforts today compound into big achievements."
        ),
        MotivationalMessage(
            id = 10,
            bengaliText = "ফোনটা একটু পাশে রাখো, বইটা হাতে নাও।",
            supportingText = "Set the phone aside and return to your books."
        ),
        MotivationalMessage(
            id = 11,
            bengaliText = "তুমি পারবে! শুধু নিজের লক্ষ্যে অটল থাকো।",
            supportingText = "You can do it—stay steady on your path."
        ),
        MotivationalMessage(
            id = 12,
            bengaliText = "মনোযোগই তোমার সবচেয়ে বড় শক্তি, তা অযথা নষ্ট করো না।",
            supportingText = "Your attention is your greatest superpower—protect it."
        ),
        MotivationalMessage(
            id = 13,
            bengaliText = "একটি অধ্যায় শেষ করা শত শত রিলস দেখার চেয়ে অনেক ভালো।",
            supportingText = "Finishing one chapter beats watching a hundred Reels."
        ),
        MotivationalMessage(
            id = 14,
            bengaliText = "শৃঙ্খলা আজ কষ্টকর হতে পারে, কিন্তু এর ফল চিরস্থায়ী।",
            supportingText = "Discipline feels tough today, but its rewards last."
        ),
        MotivationalMessage(
            id = 15,
            bengaliText = "নিজের সেরা সংস্করণ হতে চাইলে এখনই কাজে ফিরে যাও।",
            supportingText = "Return to your work to become your best self."
        ),
        MotivationalMessage(
            id = 16,
            bengaliText = "জ্ঞান অর্জন তোমাকে এমন জায়গায় নিয়ে যাবে যা বিনোদন কখনো পারবে না।",
            supportingText = "Knowledge takes you where entertainment never can."
        ),
        MotivationalMessage(
            id = 17,
            bengaliText = "আজকের গভীর মনোযোগই তোমাকে সবার থেকে এগিয়ে রাখবে।",
            supportingText = "Deep focus today sets you apart tomorrow."
        )
    )

    /**
     * Picks a random message that is strictly different from [lastIndex]
     * so the same motivational message never appears twice in a row.
     */
    fun pickNextMessage(lastIndex: Int, random: Random = Random.Default): MotivationalMessage {
        if (allMessages.size <= 1) return allMessages.first()
        val candidates = allMessages.indices.filter { it != lastIndex }
        val chosenIndex = candidates[random.nextInt(candidates.size)]
        return allMessages[chosenIndex]
    }

    fun getById(id: Int): MotivationalMessage {
        return allMessages.getOrNull(id) ?: allMessages.first()
    }
}
