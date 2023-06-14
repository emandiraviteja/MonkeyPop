package com.ravlal.buuble_shooter.game.player.dot;

import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.game.player.booster.FireBubble;
import com.ravlal.ravlal_gameengine.Game;

/**
 * Created by Raviteja on 12/06/2023
 */

public class FireDotSystem extends DotSystem {

    public FireDotSystem(FireBubble fireBubble, Game game) {
        super(fireBubble, game);
        setDotBitmap(R.drawable.dot_fire);
    }

    @Override
    protected void setDotPosition(Dot dot, float x, float y) {
        if (x <= dot.mMinX || x >= dot.mMaxX) {
            // We do not need reflection in fire dot
            dot.setPosition(-dot.mWidth, -dot.mHeight);
        } else {
            dot.setPosition(x, y);
        }
    }

}
