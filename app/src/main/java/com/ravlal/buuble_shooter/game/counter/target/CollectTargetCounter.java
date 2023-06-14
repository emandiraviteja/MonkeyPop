package com.ravlal.buuble_shooter.game.counter.target;

import com.ravlal.buuble_shooter.game.MyGameEvent;
import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.event.GameEvent;

/**
 * Created by Raviteja on 12/06/2023
 */

public class CollectTargetCounter extends TargetCounter {

    private final String mTargetText;

    public CollectTargetCounter(Game game) {
        super(game);
        mTargetText = "/" + mTarget;
    }

    @Override
    protected boolean isTargetReach() {
        return mPoints == mTarget;
    }

    @Override
    public void onStart() {
        super.onStart();
        mPoints = 0;
    }

    @Override
    protected void onDrawUI() {
        mText.setText(mPoints + mTargetText);
    }

    @Override
    public void onGameEvent(GameEvent gameEvents) {
        super.onGameEvent(gameEvents);
        if ((MyGameEvent) gameEvents == MyGameEvent.COLLECT_ITEM) {
            mPoints++;
            drawUI();

            if (isTargetReach()) {
                mTargetHaveReached = true;
            }
        }
    }

}
