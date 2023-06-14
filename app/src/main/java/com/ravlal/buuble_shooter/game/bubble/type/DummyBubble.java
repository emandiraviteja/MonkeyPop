package com.ravlal.buuble_shooter.game.bubble.type;

import com.ravlal.buuble_shooter.game.bubble.Bubble;
import com.ravlal.buuble_shooter.game.bubble.BubbleColor;
import com.ravlal.ravlal_gameengine.Game;

/**
 * Created by Raviteja on 12/06/2023
 */

public class DummyBubble extends Bubble {

    public Bubble mTargetBubble;   // A reference to the target bubble

    public DummyBubble(Game game) {
        super(game, BubbleColor.DUMMY);
        // We use DUMMY in bubble color here, so it will not be detected as floater
    }

    @Override
    public void popBubble() {
        if (mTargetBubble != null) {
            mTargetBubble.popBubble();
        } else {
            super.popBubble();
        }
    }

    @Override
    public void popFloater() {
        if (mTargetBubble != null) {
            // The target bubble will do the works
            return;
        }
        super.popFloater();
    }

}
