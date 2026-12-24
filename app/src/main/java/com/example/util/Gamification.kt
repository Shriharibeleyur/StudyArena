package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.BiologyTeal
import com.example.ui.theme.ChemistryEmerald
import com.example.ui.theme.MathsViolet
import com.example.ui.theme.PhysicsBlue
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.RankBronze
import com.example.ui.theme.RankDiamond
import com.example.ui.theme.RankGold
import com.example.ui.theme.RankGrandmaster
import com.example.ui.theme.RankLegend
import com.example.ui.theme.RankMaster
import com.example.ui.theme.RankPlatinum
import com.example.ui.theme.RankSilver
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

data class RankTier(
    val name: String,
    val minXp: Int,
    val color: Color
)

data class AvatarOption(
    val id: String,
    val label: String,
    val initials: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val icon: ImageVector
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val color: Color,
    val icon: ImageVector
)

object Gamification {
    const val XP_COMPLETE_QUIZ = 50
    const val XP_WIN_BATTLE = 100
    const val XP_DAILY_GOAL = 50
    const val XP_REVISE_WEAK_TOPIC = 75
    const val XP_PERFECT_QUIZ = 100
    const val XP_PER_LEVEL = 250

    val ranks = listOf(
        RankTier("Bronze", 0, RankBronze),
        RankTier("Silver", 500, RankSilver),
        RankTier("Gold", 1500, RankGold),
        RankTier("Platinum", 3000, RankPlatinum),
        RankTier("Diamond", 6000, RankDiamond),
        RankTier("Master", 10000, RankMaster),
        RankTier("Grandmaster", 20000, RankGrandmaster),
        RankTier("Legend", 40000, RankLegend)
    )

    val avatars = listOf(
        AvatarOption("avatar-01", "Volt", "V", PrimaryViolet, SecondaryCyan, Icons.Rounded.Bolt),
        AvatarOption("avatar-02", "Quantum", "Q", PhysicsBlue, SecondaryCyan, Icons.Rounded.Science),
        AvatarOption("avatar-03", "Apex", "A", Color(0xFFEC4899), PrimaryViolet, Icons.Rounded.RocketLaunch),
        AvatarOption("avatar-04", "Helix", "H", BiologyTeal, SuccessGreen, Icons.Rounded.Biotech),
        AvatarOption("avatar-05", "Vector", "X", MathsViolet, Color(0xFF6366F1), Icons.Rounded.Calculate),
        AvatarOption("avatar-06", "Nova", "N", WarningAmber, Color(0xFFF97316), Icons.Rounded.AutoAwesome),
        AvatarOption("avatar-07", "Aegis", "G", SecondaryCyan, PhysicsBlue, Icons.Rounded.Shield),
        AvatarOption("avatar-08", "Pulse", "P", ChemistryEmerald, BiologyTeal, Icons.Rounded.Psychology)
    )

    val achievements = listOf(
        AchievementDef(
            id = "first_quiz",
            title = "First Quiz",
            description = "Complete your first practice quiz",
            color = PhysicsBlue,
            icon = Icons.Rounded.Stars
        ),
        AchievementDef(
            id = "first_victory",
            title = "First Victory",
            description = "Win your first 1v1 Arena battle",
            color = WarningAmber,
            icon = Icons.Rounded.EmojiEvents
        ),
        AchievementDef(
            id = "perfect_score",
            title = "Perfect Score",
            description = "Score 100% accuracy in a quiz",
            color = SuccessGreen,
            icon = Icons.Rounded.WorkspacePremium
        ),
        AchievementDef(
            id = "physics_pro",
            title = "Physics Pro",
            description = "Complete 3 Physics quizzes with 70%+",
            color = PhysicsBlue,
            icon = Icons.Rounded.Bolt
        ),
        AchievementDef(
            id = "chemistry_champion",
            title = "Chemistry Champion",
            description = "Complete 3 Chemistry quizzes with 70%+",
            color = ChemistryEmerald,
            icon = Icons.Rounded.Science
        ),
        AchievementDef(
            id = "maths_master",
            title = "Maths Master",
            description = "Complete 3 Mathematics quizzes with 70%+",
            color = MathsViolet,
            icon = Icons.Rounded.Calculate
        ),
        AchievementDef(
            id = "consistent_learner",
            title = "Consistent Learner",
            description = "Hit your daily study goal",
            color = Color(0xFFF97316),
            icon = Icons.Rounded.LocalFireDepartment
        ),
        AchievementDef(
            id = "accuracy_expert",
            title = "Accuracy Expert",
            description = "Maintain 85%+ overall accuracy across 20+ questions",
            color = SecondaryCyan,
            icon = Icons.Rounded.TrackChanges
        )
    )

    fun rankForXp(xp: Int): RankTier {
        return ranks.lastOrNull { xp >= it.minXp } ?: ranks.first()
    }

    fun nextRankForXp(xp: Int): RankTier? {
        return ranks.firstOrNull { it.minXp > xp }
    }

    fun levelForXp(xp: Int): Int = (xp / XP_PER_LEVEL) + 1

    fun levelProgress(xp: Int): Float = (xp % XP_PER_LEVEL).toFloat() / XP_PER_LEVEL.toFloat()

    fun xpToNextLevel(xp: Int): Int = XP_PER_LEVEL - (xp % XP_PER_LEVEL)

    fun avatarById(id: String): AvatarOption =
        avatars.firstOrNull { it.id == id } ?: avatars.first()

    fun classifyTopic(attempted: Int, accuracyPct: Int): Pair<String, Color> {
        if (attempted < 10) return "More practice needed" to Color(0xFF94A3B8)
        return when {
            accuracyPct >= 85 -> "Excellent" to SuccessGreen
            accuracyPct >= 70 -> "Strong" to SecondaryCyan
            accuracyPct >= 50 -> "Average" to WarningAmber
            else -> "Needs Revision" to Color(0xFFF87171)
        }
    }

    fun battleSpeedBonus(remainingSec: Int, totalSec: Int, correct: Boolean): Int {
        if (!correct || totalSec <= 0) return 0
        val clamped = remainingSec.coerceIn(0, totalSec)
        return kotlin.math.round(20.0 * clamped.toDouble() / totalSec.toDouble()).toInt()
    }

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    fun subjectColor(subjectId: String): Color = when (subjectId.lowercase()) {
        "physics" -> PhysicsBlue
        "chemistry" -> ChemistryEmerald
        "mathematics", "maths" -> MathsViolet
        "biology" -> BiologyTeal
        else -> PrimaryViolet
    }

    fun rankIcon(rankName: String): ImageVector = when (rankName) {
        "Legend", "Grandmaster" -> Icons.Rounded.WorkspacePremium
        "Master", "Diamond" -> Icons.Rounded.MilitaryTech
        else -> Icons.Rounded.Shield
    }
}
