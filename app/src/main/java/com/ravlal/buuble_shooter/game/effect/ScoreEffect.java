package com.ravlal.buuble_shooter.game.effect;

import android.view.animation.OvershootInterpolator;

import com.ravlal.buuble_shooter.game.Layer;
import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite;

/**
 * Created by Raviteja on 12/06/2023
 */

public class ScoreEffect extends Sprite {

    private static final int TIME_TO_ENLARGE = 500;

    private final float mSpeedY;
    private final float mAlphaSpeed;

    private final OvershootInterpolator mInterpolator = new OvershootInterpolator();

    private long mTotalTime;

    public ScoreEffect(Game game, int drawableId) {
        super(game, drawableId);
        mSpeedY = -mPixelFactor * 500 / 1000f;
        mAlphaSpeed = -350 / 1000f;
        mLayer = Layer.EFFECT_LAYER;
    }

    public void activate(float x, float y) {
        mX = x - mWidth / 2f;
        mY = y - mHeight / 2f;
        mScale = 0;
        mAlpha = 255;
        addToGame();
        mTotalTime = 0;
    }

    @Override
    public void onUpdate(long elapsedMillis) {
        mTotalTime += elapsedMillis;
        if (mTotalTime >= 1200) {
            removeFromGame();
            mTotalTime = 0;
        } else {
            if (mTotalTime <= TIME_TO_ENLARGE) {
                mScale = mInterpolator.getInterpolation(mTotalTime * 1f / TIME_TO_ENLARGE);
            } else {
                mY += mSpeedY * elapsedMillis;
                mAlpha += mAlphaSpeed * elapsedMillis;
            }
        }
    }

}
