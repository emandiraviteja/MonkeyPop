package com.ravlal.buuble_shooter.game.bubble.type;

import com.ravlal.buuble_shooter.game.bubble.Bubble;
import com.ravlal.buuble_shooter.game.bubble.BubbleColor;
import com.ravlal.ravlal_gameengine.Game;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Raviteja on 12/06/2023
 */

public class CompositeBubble extends Bubble {

    private final List<DummyBubble> mDummyBubbles = new ArrayList<>();

    public CompositeBubble(Game game, BubbleColor bubbleColor) {
        super(game, bubbleColor);
    }

    protected void addDummyBubble(DummyBubble dummyBubble) {
        dummyBubble.mTargetBubble = this;
        mDummyBubbles.add(dummyBubble);
    }

    protected void clearDummyBubble() {
        for (DummyBubble d : mDummyBubbles) {
            d.setBubbleColor(BubbleColor.BLANK);
            d.mTargetBubble = null;
        }
    }

}
