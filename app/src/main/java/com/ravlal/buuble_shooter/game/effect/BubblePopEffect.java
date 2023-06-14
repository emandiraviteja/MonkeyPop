package com.ravlal.buuble_shooter.game.effect;

import android.graphics.Bitmap;

import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.game.Layer;
import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.sprite.AnimatedSprite;

/**
 * Created by Raviteja on 12/06/2023
 */

public class BubblePopEffect extends AnimatedSprite {

    private final float mScaleSpeed;

    public BubblePopEffect(Game game) {
        super(game, R.drawable.bubble_pop_01);
        mScaleSpeed = 6 / 1000f;
        mLayer = Layer.EFFECT_LAYER;
        // Init the animation
        mAnimatedBitmaps = new Bitmap[]{
                getBitmapFromId(R.drawable.bubble_pop_01),
                getBitmapFromId(R.drawable.bubble_pop_02),
                getBitmapFromId(R.drawable.bubble_pop_03),
                getBitmapFromId(R.drawable.bubble_pop_04),
                getBitmapFromId(R.drawable.bubble_pop_05)};
        mTimePreFrame = 100;
    }

    public void activate(float x, float y) {
        mX = x - mWidth / 2f;
        mY = y - mHeight / 2f;
        addToGame();
        startAnimation();
    }

    @Override
    public void onUpdate(long elapsedMillis) {
        mScale += mScaleSpeed * elapsedMillis;
    }

    @Override
    protected void onAnimationRepeat() {
        stopAnimation();
        removeFromGame();
    }

}
