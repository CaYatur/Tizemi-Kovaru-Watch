package com.cayadev.tizemikovaru

import com.cayadev.tizemikovaru.Stance.Companion.CHEST
import com.cayadev.tizemikovaru.Stance.Companion.HAND_L
import com.cayadev.tizemikovaru.Stance.Companion.HAND_R
import com.cayadev.tizemikovaru.Stance.Companion.HEAD
import com.cayadev.tizemikovaru.Stance.Companion.HIPS
import com.cayadev.tizemikovaru.Stance.Companion.LOWER_ARM_L
import com.cayadev.tizemikovaru.Stance.Companion.LOWER_ARM_R
import com.cayadev.tizemikovaru.Stance.Companion.NECK
import com.cayadev.tizemikovaru.Stance.Companion.SHOULDER_L
import com.cayadev.tizemikovaru.Stance.Companion.SHOULDER_R
import com.cayadev.tizemikovaru.Stance.Companion.SPINE
import com.cayadev.tizemikovaru.Stance.Companion.UPPER_ARM_L
import com.cayadev.tizemikovaru.Stance.Companion.UPPER_ARM_R

/** The stance behind each of the 16 drawings, in the notation of [Stance]. */
object Moves3D {
    val stances: Map<Pose, Stance> = HashMap<Pose, Stance>().apply {
        put(Pose.IDLE, Stance().bone(HIPS, 0f, 4f, 0f).bone(CHEST, -3f, -3f, 0f).bone(HEAD, 2f, 3f, -5f)
            .bone(UPPER_ARM_L, 2f, 0f, -10f).bone(UPPER_ARM_R, 2f, 0f, 10f).bone(LOWER_ARM_L, -14f, 0f, 6f).bone(LOWER_ARM_R, -14f, 0f, -6f)
            .footL(0.035f, 0f, 0.01f, 4f).footR(-0.035f, 0f, 0f, -12f).fists(0.35f, 0.35f))
        put(Pose.BLINK, get(Pose.IDLE)!!)
        put(Pose.WAVE, Stance().bone(HIPS, 0f, 4f, -4f).bone(SPINE, 0f, 0f, 5f).bone(CHEST, -4f, 0f, 3f).bone(HEAD, 0f, 4f, -9f)
            .bone(UPPER_ARM_L, -14f, 0f, 62f).bone(LOWER_ARM_L, -8f, 0f, 40f).bone(HAND_L, 0f, 0f, -6f)
            .bone(UPPER_ARM_R, 6f, 0f, 6f).bone(LOWER_ARM_R, -20f, 0f, -8f)
            .footL(0.045f, 0f, 0.01f, 6f).footR(-0.035f, 0f, 0f, -12f).fists(0.02f, 0.35f))
        put(Pose.WALK1, Stance().bone(HIPS, 3f, -8f, 0f).bone(SPINE, 2f, 5f, 0f).bone(CHEST, 0f, 8f, 0f).bone(HEAD, -3f, 2f, 2f)
            .bone(UPPER_ARM_L, 30f, 0f, -12f).bone(LOWER_ARM_L, -26f, 0f, 0f).bone(UPPER_ARM_R, -34f, 0f, 12f).bone(LOWER_ARM_R, -40f, 0f, 0f)
            .footL(0f, 0.02f, 0.30f, 2f, -16f).footR(0f, 0.10f, -0.28f, -2f, 36f).fists(0.5f, 0.5f))
        put(Pose.WALK2, Stance().bone(HIPS, 3f, 8f, 0f).bone(SPINE, 2f, -5f, 0f).bone(CHEST, 0f, -8f, 0f).bone(HEAD, -3f, 2f, -2f)
            .bone(UPPER_ARM_L, -34f, 0f, -12f).bone(LOWER_ARM_L, -40f, 0f, 0f).bone(UPPER_ARM_R, 30f, 0f, 12f).bone(LOWER_ARM_R, -26f, 0f, 0f)
            .footL(0f, 0.10f, -0.28f, 2f, 36f).footR(0f, 0.02f, 0.30f, -2f, -16f).fists(0.5f, 0.5f))
        put(Pose.HAPPY, Stance().hip(0f, 0.16f, 0f).bone(HIPS, 0f, 0f, 3f).bone(CHEST, -8f, 0f, 0f).bone(HEAD, -6f, 0f, 5f)
            .bone(UPPER_ARM_L, -12f, 0f, 72f).bone(LOWER_ARM_L, -6f, 0f, 30f).bone(UPPER_ARM_R, -12f, 0f, -72f).bone(LOWER_ARM_R, -6f, 0f, -30f)
            .footL(0.09f, 0.20f, -0.10f, 6f, 22f).footR(-0.05f, 0.12f, 0f, -14f, 20f).fists(0.95f, 0.95f))
        put(Pose.SIT, Stance().hip(0f, -0.40f, -0.05f).bone(HIPS, -4f, 0f, 0f).bone(SPINE, 4f, 0f, 0f).bone(CHEST, -2f, 0f, 0f).bone(HEAD, 2f, 4f, -5f)
            .bone(UPPER_ARM_L, 10f, 0f, 2f).bone(LOWER_ARM_L, -10f, 0f, -6f).bone(UPPER_ARM_R, 10f, 0f, -2f).bone(LOWER_ARM_R, -10f, 0f, 6f)
            .footL(-0.02f, 0.02f, 0.42f, 6f, 8f).footR(0.02f, 0f, 0.40f, -6f, 8f).fists(0.15f, 0.15f))
        put(Pose.SLEEP, Stance().hip(0f, -0.74f, -0.05f).bone(HIPS, -10f, 0f, 0f).bone(SPINE, 12f, 0f, 0f).bone(CHEST, 6f, 0f, 0f)
            .bone(NECK, -8f, 0f, 0f).bone(HEAD, -4f, 8f, 16f).bone(UPPER_ARM_L, 0f, -66f, 16f).bone(LOWER_ARM_L, 0f, -40f, 0f)
            .bone(UPPER_ARM_R, 0f, 66f, -16f).bone(LOWER_ARM_R, 0f, 40f, 0f)
            .footL(-0.02f, 0f, 0.44f, 4f).footR(0.02f, 0f, 0.40f, -4f).fists(0.4f, 0.4f))
        put(Pose.HELD, Stance().bone(HIPS, 6f, 0f, 0f).bone(SPINE, -2f, 0f, 0f).bone(CHEST, -8f, 0f, 0f).bone(HEAD, -4f, 0f, 4f)
            .bone(UPPER_ARM_L, -10f, 0f, 80f).bone(LOWER_ARM_L, -6f, 0f, 22f).bone(UPPER_ARM_R, -10f, 0f, -80f).bone(LOWER_ARM_R, -6f, 0f, -22f)
            .footL(0.06f, 0.20f, 0.16f, 12f, 30f).footR(-0.05f, 0.05f, 0.02f, -14f, 40f).fists(0.05f, 0.05f))
        put(Pose.GRAB, Stance().hip(0f, -0.04f, 0.05f).bone(HIPS, 10f, 0f, 0f).bone(SPINE, 6f, 0f, 0f).bone(CHEST, 2f, 0f, 0f)
            .bone(NECK, -6f, 0f, 0f).bone(HEAD, -8f, -6f, 0f).bone(UPPER_ARM_L, 0f, -50f, 48f).bone(LOWER_ARM_L, 0f, -10f, 4f)
            .bone(UPPER_ARM_R, 0f, 100f, -34f).bone(LOWER_ARM_R, 0f, 4f, 0f)
            .footL(0.04f, 0f, 0.24f, 6f).footR(-0.03f, 0.05f, -0.28f, -8f, 26f).fists(0.12f, 0.12f))
        put(Pose.PUSH, Stance().hip(0f, -0.07f, 0.04f).bone(HIPS, 14f, 0f, 0f).bone(SPINE, 6f, 0f, 0f).bone(CHEST, 2f, 0f, 0f)
            .bone(NECK, -6f, 0f, 0f).bone(HEAD, -10f, -4f, 0f).bone(UPPER_ARM_L, 0f, -58f, 48f).bone(LOWER_ARM_L, 0f, -4f, 10f).bone(HAND_L, 0f, -4f, 64f)
            .bone(UPPER_ARM_R, 0f, 104f, -46f).bone(LOWER_ARM_R, 0f, 4f, -8f).bone(HAND_R, 0f, 4f, -64f)
            .footL(0.03f, 0f, 0.18f, 6f).footR(-0.03f, 0.06f, -0.40f, -8f, 32f).fists(0.02f, 0.02f))
        put(Pose.POKE, Stance().bone(HIPS, 0f, 0f, 2f).bone(SPINE, 0f, 0f, -2f).bone(CHEST, 2f, 0f, 0f).bone(HEAD, 6f, 0f, 5f)
            .bone(SHOULDER_L, 0f, 0f, 5f).bone(SHOULDER_R, 0f, 0f, -5f).bone(UPPER_ARM_L, 10f, 0f, 16f).bone(LOWER_ARM_L, 0f, 0f, -88f)
            .bone(UPPER_ARM_R, 10f, 0f, -16f).bone(LOWER_ARM_R, 0f, 0f, 88f)
            .footL(0.07f, 0f, 0.01f, 12f).footR(-0.07f, 0f, 0f, -12f).fists(0.95f, 0.95f))
        put(Pose.BONK, Stance().hip(0f, -0.02f, 0f).bone(HIPS, 0f, 0f, 4f).bone(SPINE, 2f, 0f, 3f).bone(CHEST, 2f, 0f, 3f).bone(HEAD, 6f, 0f, 12f)
            .bone(UPPER_ARM_R, 0f, 34f, -84f).bone(LOWER_ARM_R, 0f, 20f, -64f).bone(UPPER_ARM_L, 4f, 0f, 4f).bone(LOWER_ARM_L, -30f, 0f, 4f)
            .footL(0.07f, 0f, -0.02f, 14f).footR(-0.03f, 0f, 0.04f, 14f).fists(0.3f, 0.2f))
        put(Pose.FLUNG, Stance().bone(HIPS, -8f, 0f, 0f).bone(SPINE, -4f, 0f, 0f).bone(CHEST, -8f, 0f, 0f).bone(HEAD, -6f, 0f, -6f)
            .bone(UPPER_ARM_L, 0f, -20f, 70f).bone(LOWER_ARM_L, 0f, -14f, 14f).bone(UPPER_ARM_R, 0f, 20f, -66f).bone(LOWER_ARM_R, 0f, 14f, -10f)
            .footL(0.10f, 0.34f, 0.38f, 14f, -20f).footR(-0.06f, 0.18f, 0.30f, -10f, -14f).fists(0.05f, 0.05f))
        put(Pose.DANCE1, Stance().hip(0.02f, -0.02f, 0f).bone(HIPS, 0f, 6f, 6f).bone(SPINE, 0f, -3f, -6f).bone(CHEST, -4f, -3f, -4f).bone(HEAD, 0f, 0f, 8f)
            .bone(UPPER_ARM_L, -10f, 0f, 82f).bone(LOWER_ARM_L, -6f, 0f, 40f).bone(UPPER_ARM_R, 10f, 0f, -16f).bone(LOWER_ARM_R, 0f, 0f, 88f)
            .footL(0.10f, 0f, 0.02f, 16f).footR(-0.04f, 0.05f, 0f, -16f, 26f).fists(0.95f, 0.9f))
        put(Pose.DANCE2, Stance().hip(-0.02f, -0.02f, 0f).bone(HIPS, 0f, -6f, -6f).bone(SPINE, 0f, 3f, 6f).bone(CHEST, -4f, 3f, 4f).bone(HEAD, 0f, 0f, -8f)
            .bone(UPPER_ARM_R, -10f, 0f, -82f).bone(LOWER_ARM_R, -6f, 0f, -40f).bone(UPPER_ARM_L, 10f, 0f, 16f).bone(LOWER_ARM_L, 0f, 0f, -88f)
            .footL(0.04f, 0.05f, 0f, 16f, 26f).footR(-0.10f, 0f, 0.02f, -16f).fists(0.9f, 0.95f))
    }
}
