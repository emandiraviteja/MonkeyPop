package com.ravlal.monkeypop.services.ads

import java.util.concurrent.atomic.AtomicInteger

/** Ensures one rewarded-ad attempt completes once; late reward callbacks cannot grant. */
internal class RewardCompletionGate {
    // 0=open, 1=reward callback delivered, 2=closed without reward.
    private val state = AtomicInteger(0)

    /** Claim and deliver the reward at the verified SDK callback, without waiting for dismissal. */
    fun markEarned(): Boolean = state.compareAndSet(0, 1)

    /** Returns true only when the ad closes before any verified reward callback. */
    fun completeWithoutReward(): Boolean = state.compareAndSet(0, 2)
}
