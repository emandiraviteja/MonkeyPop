package com.ravlal.buuble_shooter.ui.dialog;

import android.widget.ImageView;
import android.widget.TextView;

import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.level.MyLevel;
import com.ravlal.buuble_shooter.sound.MySoundEvent;
import com.ravlal.buuble_shooter.ui.UIEffect;
import com.ravlal.ravlal_gameengine.ui.GameActivity;
import com.ravlal.ravlal_gameengine.ui.GameDialog;

/**
 * Created by Raviteja on 12/06/2023
 */

public class StartDialog extends GameDialog {

    public StartDialog(GameActivity activity, MyLevel level) {
        super(activity);
        setContentView(R.layout.dialog_start);
        setRootLayoutId(R.layout.dialog_game_container);
        setEnterAnimationId(R.anim.enter_from_top);
        setExitAnimationId(R.anim.exit_to_bottom);
        init(level);
    }

    private void init(MyLevel level) {
        // Init level text
        TextView txtLevel = (TextView) findViewById(R.id.txt_target);
        txtLevel.setText(level.mLevelType.getTargetStringId());

        // Init target image
        ImageView imageTarget = (ImageView) findViewById(R.id.image_start_target);
        imageTarget.setImageResource(level.mLevelType.getTargetDrawableId());

        // Init target text
        TextView txtTarget = (TextView) findViewById(R.id.txt_start_target);
        txtTarget.setText(String.valueOf(level.mTarget));

        // Init player image
        ImageView imagePlayer = (ImageView) findViewById(R.id.image_monkey);
        imagePlayer.setImageResource(level.mLevelType.getAnimalDrawableId());

        //Init pop effect
        UIEffect.createPopUpEffect(imagePlayer);
        UIEffect.createPopUpEffect(findViewById(R.id.image_fox_bg), 2);

        // Dismiss the dialog after 1500ms
        imageTarget.postDelayed(new Runnable() {
            @Override
            public void run() {
                dismiss();
            }
        }, 1500);
    }

    @Override
    protected void onShow() {
        mParent.getSoundManager().playSound(MySoundEvent.START_GAME);
    }

    @Override
    protected void onDismiss() {
        mParent.getSoundManager().playSound(MySoundEvent.SWEEP_OUT);
    }

    @Override
    protected void onHide() {
        startGame();
    }

    public void startGame() {
        // Override this method to start the game
    }

}
