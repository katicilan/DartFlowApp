package com.example.myapplication

enum class DartMode(val displayName: String) {
    CRICKET("Cricket"),
    MODE_301("301"),
    MODE_501("501"),
    MODE_701("701"),
    MODE_1001("1001")
}

enum class InMode(val displayName: String) {
    STRAIGHT_IN("Straight In"),
    DOUBLE_IN("Double In")
}

enum class OutMode(val displayName: String) {
    SINGLE_OUT("Single Out"),
    DOUBLE_OUT("Double Out"),
    MASTER_OUT("Master Out")
}

enum class StarterRule(val displayName: String) {
    ALTERNATING("Naizmjenično po legu"),
    RANDOM("Nasumični početak")
}

enum class CricketVariant(val displayName: String) {
    STANDARD("Standardni Cricket"),
    RANDOM("Random Cricket"),
    NO_SCORE("No Score Cricket")
}

enum class BotDifficulty(val displayName: String, val minTurn: Int, val maxTurn: Int, val checkoutChance: Double) {
    NONE("Bez bota", 0, 0, 0.0),
    EASY("Bot: Laki (PPT ~35)", 15, 55, 0.15),
    MEDIUM("Bot: Srednji (PPT ~55)", 35, 80, 0.35),
    HARD("Bot: Teški (PPT ~75)", 55, 105, 0.60),
    PRO("Bot: Pro (PPT ~95)", 75, 140, 0.85)
}
