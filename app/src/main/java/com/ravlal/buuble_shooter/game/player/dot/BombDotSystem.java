package com.ravlal.buuble_shooter.game.player.dot;

import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.game.Layer;
import com.ravlal.buuble_shooter.game.bubble.Bubble;
import com.ravlal.buuble_shooter.game.player.booster.BombBubble;
import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite;

/**
 * Created by Raviteja on 12/06/2023
 */

public class BombDotSystem extends DotSystem {

    private final BoosterHint mBoosterHint;

    public BombDotSystem(BombBubble bombBubble, Game game) {
        super(bombBubble, game);
        mBoosterHint = new BoosterHint(game);
        setDotBitmap(R.drawable.dot_bomb);
    }

    @Override
    public void onUpdate(long elapsedMillis) {
        super.onUpdate(elapsedMillis);
        checkHint();
    }

    private void checkHint() {
        if (!mIsAddToScreen) {
            return;
        }
        for (Dot currentDot : mDotPool) {
            // We check the first dot collide with bubble
            Dot nextDot = currentDot.mNextDot;
            if (nextDot != null && nextDot.mIsCollide) {
                // Get the bubble collide with previous dot
                Bubble bubble = nextDot.mCollideBubble.getCollidedBubble(currentDot);
                mBoosterHint.setPosition(bubble.mX + bubble.mWidth / 2f,
                        bubble.mY + bubble.mHeight / 2f);
                mBoosterHint.mIsVisible = true;
                return;   // We only check the first one found
            }
        }
        // Hide the hint if the dot not collide with any bubble
        mBoosterHint.mIsVisible = false;
    }

    @Override
    protected void addDot() {
        super.addDot();
        mBoosterHint.addToGame();
    }

    @Override
    protected void removeDot() {
        super.removeDot();
        mBoosterHint.removeFromGame();
    }

    private static class BoosterHint extends Sprite {

        public BoosterHint(Game game) {
            super(game, R.drawable.bomb_hint);
            mLayer = Layer.EFFECT_LAYER;
        }

        public void setPosition(float x, float y) {
            mX = x - mWidth / 2f;
            mY = y - mHeight / 2f;
        }

        @Override
        public void onUpdate(long elapsedMillis) {
        }

    }

}
