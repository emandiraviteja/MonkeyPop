package com.ravlal.buuble_shooter.game.counter.target;

import com.ravlal.buuble_shooter.game.MyGameEvent;
import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.event.GameEvent;

/**
 * Created by Raviteja on 12/06/2023
 */

public class PopTargetCounter extends TargetCounter {

    public PopTargetCounter(Game game) {
        super(game);
    }

    @Override
    protected boolean isTargetReach() {
        return mPoints == 0;
    }

    @Override
    public void onStart() {
        super.onStart();
        mPoints = mTarget;
    }

    @Override
    protected void onDrawUI() {
        mText.setText(String.valueOf(mPoints));
    }

    @Override
    public void onGameEvent(GameEvent gameEvents) {
        super.onGameEvent(gameEvents);
        switch ((MyGameEvent) gameEvents) {
            case BUBBLE_POP:
                mPoints--;
                drawUI();

                if (isTargetReach()) {
                    mTargetHaveReached = true;
                }
                break;
            case BUBBLE_HIT:
                mPoints++;
                drawUI();
                break;
        }
    }

}
