package com.breatheonline.breathe.ui.screens

internal const val GUIDES_HOST = "https://breatheonline.app"

internal data class Guide(val emoji: String, val title: String, val summary: String, val path: String)

internal data class GuideSection(val title: String, val guides: List<Guide>)

/** Mirrors the website's Learn page (LearnPage.tsx). The guides themselves are in English. */
internal val GUIDE_SECTIONS = listOf(
    GuideSection(
        "Breathing techniques",
        listOf(
            Guide("🟦", "Box Breathing (4-4-4-4)", "Equal counts for focus and calm under pressure. Used by Navy SEALs.", "/breathing/box-breathing"),
            Guide("🌙", "4-7-8 Breathing", "The long-exhale technique for falling asleep faster, naturally.", "/breathing/4-7-8"),
            Guide("🌊", "Coherent Breathing", "Five in, five out. The gentlest way to raise HRV and lower stress.", "/breathing/coherent"),
            Guide("🌿", "Belly (Diaphragmatic) Breathing", "The foundation: breathe with your diaphragm, not your chest.", "/breathing/belly-breathing"),
            Guide("💨", "The Physiological Sigh", "Double inhale, long exhale — the fastest way to calm down.", "/breathing/physiological-sigh"),
            Guide("🔥", "Wim Hof Method", "Rapid cycles and breath holds for energy and cold tolerance.", "/breathing/wim-hof"),
            Guide("☀️", "Morning Ritual", "A 3-minute sequence to start the day focused, before coffee.", "/breathing/morning-ritual"),
            Guide("☯️", "Alternate Nostril (Nadi Shodhana)", "The yogic technique for steadying an agitated mind in five minutes.", "/breathing/alternate-nostril"),
            Guide("👄", "Pursed-Lip Breathing", "What respiratory therapists teach first for shortness of breath.", "/breathing/pursed-lip"),
        ),
    ),
    GuideSection(
        "Compare & choose",
        listOf(
            Guide("⚖️", "Box Breathing vs 4-7-8", "Equal breath steadies you, long exhale sedates you. Pick the right one.", "/breathing/box-vs-4-7-8"),
            Guide("👃", "Nose vs Mouth Breathing", "What your nose does that your mouth cannot — and when mouth is fine.", "/breathing/nose-vs-mouth"),
            Guide("🧘", "How to Breathe During Meditation", "The beginner question: watch the breath, do not manage it.", "/breathing/during-meditation"),
            Guide("📐", "The Buteyko Method", "Breathe less, not deeper — and an honest look at the evidence.", "/breathing/buteyko"),
        ),
    ),
    GuideSection(
        "For a specific situation",
        listOf(
            Guide("😰", "Breathing for Anxiety", "Interrupt a panic spiral in 60–90 seconds, no medication needed.", "/breathing/anxiety"),
            Guide("🎤", "Before Public Speaking", "Steady a shaking voice and calm your hands backstage.", "/breathing/public-speaking"),
            Guide("🎯", "Focus & Concentration", "A 3-minute routine to start deep work or study without drifting.", "/breathing/focus"),
            Guide("🩺", "High Blood Pressure", "What the evidence honestly supports — and what it does not.", "/breathing/high-blood-pressure"),
            Guide("🏃", "Breathing While Running", "Rhythmic 3:2 breathing, nose vs mouth, and killing side stitches.", "/breathing/running"),
            Guide("🧒", "Breathing for Kids", "Six playful calm-down exercises for children, with safety notes.", "/breathing/for-kids"),
            Guide("🌀", "Racing Thoughts at 3am", "You cannot out-think overthinking — change the body state instead.", "/breathing/racing-thoughts"),
            Guide("💼", "The 2-Minute Desk Reset", "Discreet reset between meetings. Nobody can tell you are doing it.", "/breathing/desk-reset"),
            Guide("😤", "Calm Down When Angry", "The 90-second rule and the long exhale that drains the surge.", "/breathing/anger"),
            Guide("🤢", "Breathing for Nausea", "Slow breathing to ease queasiness and motion sickness.", "/breathing/nausea"),
            Guide("🌊", "Breathing Through a Craving", "Urge surfing — ride out the wave instead of fighting it.", "/breathing/cravings"),
            Guide("🧊", "Ice Baths & Cold Water", "Control the cold-shock gasp safely — and the rule that keeps it safe.", "/breathing/cold-exposure"),
            Guide("🎤", "Breath Support for Singing", "Stop running out of air mid-phrase — control the exhale.", "/breathing/for-singing"),
        ),
    ),
    GuideSection(
        "The science",
        listOf(
            Guide("⚡", "Why Slow Breathing Calms You", "The vagus nerve, HRV, and what happens at six breaths a minute.", "/science/slow-breathing"),
            Guide("🐯", "Fight-or-Flight & the False Alarm", "Why adrenaline fires with no real threat — and how to switch it off.", "/science/fight-or-flight"),
            Guide("🧠", "How to Stimulate the Vagus Nerve", "What genuinely works — and what the wellness industry oversells.", "/science/vagus-nerve"),
            Guide("⏱️", "Breath Holds & CO₂ Tolerance", "Why you feel the urge to breathe, and how to train it safely.", "/breathing/breath-hold"),
        ),
    ),
    GuideSection(
        "Sleep",
        listOf(
            Guide("😴", "Breathwork for Deep Sleep", "Activate rest-and-digest so you fall asleep faster and wake less.", "/sleep/breathwork-for-deep-sleep"),
            Guide("💤", "Why Sleep Is So Important", "Seven science-backed reasons sleep runs everything else.", "/sleep/why-sleep-is-important"),
            Guide("😮‍💨", "What Is Sleep Apnea?", "Types, warning signs, and where breathing training fits in.", "/sleep/what-is-sleep-apnea"),
        ),
    ),
)
