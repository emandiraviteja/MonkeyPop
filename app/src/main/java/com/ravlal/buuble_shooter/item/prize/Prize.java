package com.ravlal.buuble_shooter.item.prize;

/**
 * Created by Raviteja on 12/06/2023
 */

public class Prize {

    private final String mName;
    private final int mNum;

    private int mDrawableId;

    public Prize(String name, int num) {
        mName = name;
        mNum = num;
    }

    public String getName() {
        return mName;
    }

    public int getDrawableResId() {
        return mDrawableId;
    }

    public int getNum() {
        return mNum;
    }

    public void setView(int drawableId) {
        mDrawableId = drawableId;
    }

}
