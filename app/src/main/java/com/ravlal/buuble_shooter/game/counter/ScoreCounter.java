package com.ravlal.buuble_shooter.game.counter;

import android.widget.TextView;

import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.game.MyGameEvent;
import com.ravlal.buuble_shooter.level.MyLevel;
import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.UIGameObject;
import com.ravlal.ravlal_gameengine.event.GameEvent;

/**
 * Created by Raviteja on 12/06/2023
 */

public class ScoreCounter extends UIGameObject {

    private static final int POINTS_GAINED_PER_BUBBLE = 10;

    private final MyLevel mLevel;
    private final TextView mText;
    private int mPoints;

    public ScoreCounter(Game game) {
        super(game);
        mLevel = (MyLevel) game.getLevel();
        mText = (TextView) game.getGameActivity().findViewById(R.id.txt_score);
    }

    @Override
    public void onStart() {
        mPoints = 0;
        drawUI();
    }

    @Override
    public void onUpdate(long elapsedMillis) {
    }

    @Override
    protected void onDrawUI() {
        mText.setText(String.valueOf(mPoints));
    }

    @Override
    public void onGameEvent(GameEvent gameEvents) {
        if (gameEvents == MyGameEvent.BUBBLE_POP) {
            mPoints += POINTS_GAINED_PER_BUBBLE;
            mLevel.mScore = mPoints;
            drawUI();
        }
    }

}
