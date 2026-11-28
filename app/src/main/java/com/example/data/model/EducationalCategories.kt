package com.example.data.model

data class EducationalCategory(
    val id: String,
    val title: String,
    val keywords: List<String>
)

data class RestrictedCategory(
    val id: String,
    val title: String,
    val keywords: List<String>
)

object EducationalContentCatalog {

    val allowedCategories: List<EducationalCategory> = listOf(
        EducationalCategory(
            id = "educational_videos",
            title = "Educational Videos",
            keywords = listOf(
                "education", "educational", "learn", "learning", "lesson", "lecture",
                "tutorial", "explained", "study", "knowledge", "শিক্ষা", "পড়াশোনা", "লেকচার", "ক্লাস"
            )
        ),
        EducationalCategory(
            id = "science_tech",
            title = "Science and Technology",
            keywords = listOf(
                "science", "technology", "tech", "ai", "robotics", "space", "nasa", "engineering",
                "innovation", "quantum", "astronomy", "বিজ্ঞান", "প্রযুক্তি"
            )
        ),
        EducationalCategory(
            id = "mathematics",
            title = "Mathematics",
            keywords = listOf(
                "math", "mathematics", "algebra", "geometry", "calculus", "trigonometry",
                "equation", "theorem", "arithmetic", "গণিত", "অঙ্ক", "বীজগণিত", "জ্যামিতি"
            )
        ),
        EducationalCategory(
            id = "physics_chemistry",
            title = "Physics and Chemistry",
            keywords = listOf(
                "physics", "chemistry", "organic", "molecule", "atom", "gravity", "thermodynamics",
                "reaction", "periodic table", "optics", "পদার্থ", "রসায়ন"
            )
        ),
        EducationalCategory(
            id = "english_learning",
            title = "English Learning",
            keywords = listOf(
                "english", "grammar", "vocabulary", "spoken english", "ielts", "toefl",
                "pronunciation", "idiom", "tense", "sentence", "ইংরেজি", "স্পোকেন"
            )
        ),
        EducationalCategory(
            id = "general_knowledge",
            title = "General Knowledge",
            keywords = listOf(
                "general knowledge", "gk", "trivia", "quiz", "world facts", "geography",
                "current affairs", "সাধারণ জ্ঞান", "বিশ্ব"
            )
        ),
        EducationalCategory(
            id = "islamic_education",
            title = "Islamic Educational Content",
            keywords = listOf(
                "islam", "islamic", "quran", "hadith", "sunnah", "tafsir", "seerah",
                "dua", "islamic reminder", "কুরআন", "হাদিস", "ইসলামিক", "ওয়াজ", "দাওয়াহ"
            )
        ),
        EducationalCategory(
            id = "programming_coding",
            title = "Programming and Coding",
            keywords = listOf(
                "programming", "coding", "code", "developer", "kotlin", "python", "java",
                "javascript", "android", "algorithm", "software", "web dev", "প্রোগ্রামিং", "কোডিং"
            )
        ),
        EducationalCategory(
            id = "career_guidance",
            title = "Career Guidance",
            keywords = listOf(
                "career", "resume", "cv", "interview", "job prep", "skill", "internship",
                "scholarship", "freelancing", "ক্যারিয়ার", "চাকরি", "ইন্টারভিউ"
            )
        ),
        EducationalCategory(
            id = "motivational_study",
            title = "Motivational Study Content",
            keywords = listOf(
                "study motivation", "focus", "pomodoro", "study tips", "productivity",
                "discipline", "exam motivation", "studytok", "studygram", "মোটিভেশন", "মনোযোগ"
            )
        ),
        EducationalCategory(
            id = "competitive_exam",
            title = "Competitive Exam Preparation",
            keywords = listOf(
                "exam", "bcs", "hsc", "ssc", "admission", "upsc", "jee", "neet", "sat",
                "gre", "bank job", "preparation", "পরীক্ষা", "বিসিএস", "ভর্তি"
            )
        ),
        EducationalCategory(
            id = "historical_facts",
            title = "Historical and Educational Facts",
            keywords = listOf(
                "history", "historical", "ancient", "civilization", "biography", "facts",
                "did you know", "documentary", "ইতিহাস", "তথ্য"
            )
        )
    )

    val blockedCategories: List<RestrictedCategory> = listOf(
        RestrictedCategory(
            id = "entertainment_reels",
            title = "Entertainment Reels",
            keywords = listOf("entertainment", "reels", "fyp", "foryou", "বিনোদন")
        ),
        RestrictedCategory(
            id = "dance_videos",
            title = "Dance Videos",
            keywords = listOf("dance", "choreography", "dancing", "lipsync", "নাচ")
        ),
        RestrictedCategory(
            id = "comedy_memes",
            title = "Comedy and Unnecessary Memes",
            keywords = listOf("comedy", "meme", "memes", "funny", "prank", "roast", "joke", "কমেডি", "ফানি", "মিম")
        ),
        RestrictedCategory(
            id = "random_viral",
            title = "Random Viral Videos",
            keywords = listOf("viral", "trending", "challenge", "tiktok", "ভাইরাল")
        ),
        RestrictedCategory(
            id = "time_wasting",
            title = "Time-Wasting Content",
            keywords = listOf("timepass", "bore", "satisfying", "asmr", "unboxing")
        ),
        RestrictedCategory(
            id = "celebrity_content",
            title = "Unnecessary Celebrity Content",
            keywords = listOf("celebrity", "gossip", "bollywood", "hollywood", "paparazzi", "actress", "actor")
        ),
        RestrictedCategory(
            id = "distracting_entertainment",
            title = "Distracting Entertainment Videos",
            keywords = listOf("drama", "serial", "vlog", "party", "gaming clip", "trailer")
        )
    )

    val defaultEnabledCategoryIds: Set<String> = allowedCategories.map { it.id }.toSet()
}
