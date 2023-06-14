package com.ravlal.buuble_shooter.game.counter.combo;

import com.ravlal.buuble_shooter.R;

/**
 * Created by Raviteja on 12/06/2023
 */

public enum Combo {
    WOW,
    GOOD,
    WONDERFUL;

    public int getDrawableId() {
        switch (this) {
            case WOW:
                return R.drawable.text_wow;
            case GOOD:
                return R.drawable.text_good;
            case WONDERFUL:
                return R.drawable.text_wonderful;
        }
        return 0;
    }

}
