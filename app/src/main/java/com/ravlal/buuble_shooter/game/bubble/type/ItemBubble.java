package com.ravlal.buuble_shooter.game.bubble.type;

import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.game.MyGameEvent;
import com.ravlal.buuble_shooter.game.bubble.Bubble;
import com.ravlal.buuble_shooter.game.bubble.BubbleColor;
import com.ravlal.buuble_shooter.game.effect.BubblePopEffect;
import com.ravlal.buuble_shooter.game.effect.ItemEffect;
import com.ravlal.buuble_shooter.sound.MySoundEvent;
import com.ravlal.ravlal_gameengine.Game;

/**
 * Created by Raviteja on 12/06/2023
 */

public class ItemBubble extends Bubble {

    private static final float ITEM_SCALE = 1.3f;

    private final ItemEffect mItemEffect;
    private final BubblePopEffect mBubblePopEffect;

    private boolean mIsItem = true;

    public ItemBubble(Game game) {
        super(game, BubbleColor.ITEM);
        mItemEffect = new ItemEffect(game, R.drawable.nut);
        mBubblePopEffect = new BubblePopEffect(game);
        mLayer++;   // We want the item float on top of bubbles
    }

    @Override
    public void onStart() {
        super.onStart();
        // Init scale
        mScale = ITEM_SCALE;
        mItemEffect.mScale = ITEM_SCALE;
        mBubblePopEffect.mScale = ITEM_SCALE;
    }

    @Override
    public void popBubble() {
        if (mIsItem) {
            // We pop the item if it hasn't been collected
            popItem();
        } else {
            // Otherwise, we pop the bubble
            super.popBubble();
        }
    }

    @Override
    public void popFloater() {
        if (mIsItem) {
            // We pop the item if it hasn't been collected
            popItem();
        } else {
            // Otherwise, we pop the floater
            super.popFloater();
        }
    }

    private void popItem() {
        mItemEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f);
        mBubblePopEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f);
        setBubbleColor(BubbleColor.BLANK);
        gameEvent(MyGameEvent.COLLECT_ITEM);
        mGame.getSoundManager().playSound(MySoundEvent.COLLECT_ITEM);
        mScale = 1;
        mIsItem = false;
    }

}
