package com.ravlal.buuble_shooter.ui.dialog;

import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;

import com.ravlal.buuble_shooter.MainActivity;
import com.ravlal.buuble_shooter.R;
import com.ravlal.buuble_shooter.database.DatabaseHelper;
import com.ravlal.buuble_shooter.item.Item;
import com.ravlal.buuble_shooter.item.product.Product;
import com.ravlal.buuble_shooter.sound.MySoundEvent;
import com.ravlal.buuble_shooter.ui.UIEffect;
import com.ravlal.ravlal_gameengine.ui.GameActivity;
import com.ravlal.ravlal_gameengine.ui.GameDialog;

/**
 * Created by Raviteja on 12/06/2023
 */

public class ConfirmDialog extends GameDialog implements View.OnClickListener {

    private final Product mProduct;
    private final DatabaseHelper mDatabaseHelper;

    private int mSelectedId;

    public ConfirmDialog(GameActivity activity, Product product) {
        super(activity);
        setContentView(R.layout.dialog_confirm);
        setRootLayoutId(R.layout.dialog_container);
        setEnterAnimationId(R.anim.enter_from_center);
        setExitAnimationId(R.anim.exit_to_center);
        mProduct = product;
        mDatabaseHelper = ((MainActivity) activity).getDatabaseHelper();
        init();
    }

    private void init() {
        //Init product image
        ImageView imageProduct = (ImageView) findViewById(R.id.image_product);
        imageProduct.setImageResource(mProduct.getDrawableId());

        // Init button
        ImageButton btnCancel = (ImageButton) findViewById(R.id.btn_cancel);
        ImageButton btnConfirm = (ImageButton) findViewById(R.id.btn_confirm);
        btnCancel.setOnClickListener(this);
        btnConfirm.setOnClickListener(this);
        UIEffect.createButtonEffect(btnCancel);
        UIEffect.createButtonEffect(btnConfirm);

        // Init pop up
        UIEffect.createPopUpEffect(btnConfirm);
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.btn_cancel) {
            mParent.getSoundManager().playSound(MySoundEvent.BUTTON_CLICK);
            dismiss();
        } else if (id == R.id.btn_confirm) {
            mParent.getSoundManager().playSound(MySoundEvent.BUTTON_CLICK);
            mSelectedId = id;
            buy();
            dismiss();
        }
    }

    private void buy() {
        // Check is player has enough saving coin
        int price = mProduct.getPrice();
        int saving = mDatabaseHelper.getItemNum(Item.COIN);
        if (saving < price) {
            // Show the ad dialog if saving not enough
            mSelectedId = R.id.btn_watch_ad;
            return;
        }

        // Update coin from db
        mDatabaseHelper.updateItemNum(Item.COIN, saving - price);

        // Update item from db
        int num = mDatabaseHelper.getItemNum(mProduct.getName());
        mDatabaseHelper.updateItemNum(mProduct.getName(), num + 1);
    }

    @Override
    protected void onShow() {
        mParent.getSoundManager().playSound(MySoundEvent.SWEEP_IN);
    }

    @Override
    protected void onDismiss() {
        mParent.getSoundManager().playSound(MySoundEvent.SWEEP_OUT);
    }

    @Override
    protected void onHide() {
        if (mSelectedId == R.id.btn_watch_ad) {
            AdCoinDialog adCoinDialog = new AdCoinDialog(mParent);
            mParent.showDialog(adCoinDialog);
        } else if (mSelectedId == R.id.btn_confirm) {
            NewBoosterDialog newBoosterDialog = new NewBoosterDialog(mParent, mProduct.getDrawableId());
            mParent.showDialog(newBoosterDialog);
            updateCoin();
        }
    }

    public void updateCoin() {
        // Override this method to update coin num
    }

}
