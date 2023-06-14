package com.ravlal.buuble_shooter.game.effect;

import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.game.Layer;
import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite;

/**
 * Created by Raviteja on 12/06/2023
 */

public class HintEffect extends Sprite {

    private final HintEffectBg mHintEffectBg;

    public HintEffect(Game game) {
        super(game, R.drawable.bubble_blank_debug);
        mHintEffectBg = new HintEffectBg(game);
        mLayer = Layer.EFFECT_LAYER;
    }

    public void activate(float x, float y) {
        mX = x - mWidth / 2f;
        mY = y - mHeight / 2f;
        mHintEffectBg.activate(x, y);
        addToGame();
    }

    @Override
    public void onRemove() {
        mHintEffectBg.removeFromGame();
    }

    @Override
    public void onUpdate(long elapsedMillis) {
    }

    private static class HintEffectBg extends Sprite {

        public HintEffectBg(Game game) {
            super(game, R.drawable.bubble_bg);
            mLayer = Layer.BACKGROUND_LAYER;
        }

        public void activate(float x, float y) {
            mX = x - mWidth / 2f;
            mY = y - mHeight / 2f;
            addToGame();
        }

        @Override
        public void onUpdate(long elapsedMillis) {
        }

    }

}
