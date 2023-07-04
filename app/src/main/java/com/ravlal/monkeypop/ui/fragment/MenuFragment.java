package com.ravlal.monkeypop.ui.fragment;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.firebase.analytics.FirebaseAnalytics;
import com.ravlal.monkeypop.R;
import com.ravlal.monkeypop.sound.MySoundEvent;
import com.ravlal.monkeypop.ui.TransitionEffect;
import com.ravlal.monkeypop.ui.UIEffect;
import com.ravlal.monkeypop.ui.dialog.ExitDialog;
import com.ravlal.monkeypop.ui.dialog.SettingDialog;
import com.ravlal.ravlal_gameengine.ui.GameFragment;
import com.ravlal.ravlalnotify.Notify;

/**
 * Created by Raviteja on 12/06/2023
 */

public class MenuFragment extends GameFragment implements View.OnClickListener,
        TransitionEffect.OnTransitionListener {
    private TransitionEffect mTransitionEffect;

    public MenuFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_menu, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mTransitionEffect = new TransitionEffect(getGameActivity());
        mTransitionEffect.setListener(this);
        init();
    }

    private void init() {
        // Init logo
        ImageView imageLogoBg = (ImageView) getView().findViewById(R.id.image_logo_bg);
        ImageView imageLogo = (ImageView) getView().findViewById(R.id.image_logo);
        imageLogo.setScaleX(0);
        imageLogo.setScaleY(0);
        imageLogo.animate()
                .setStartDelay(300)
                .setDuration(1000)
                .scaleX(1)
                .scaleY(1)
                .setInterpolator(new OvershootInterpolator());

        PackageInfo pInfo = null;
        try {
            pInfo = getActivity().getPackageManager().
                    getPackageInfo(getActivity().getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException e) {
            throw new RuntimeException(e);
        }
        String version = pInfo.versionName;
        Log.e("version_app", version);

        TextView d = (TextView) getView().findViewById(R.id.app_version);
        d.setText("v"+version);

        // Init button
        ImageButton btnSetting = (ImageButton) getView().findViewById(R.id.btn_setting);
        ImageButton btnStart = (ImageButton) getView().findViewById(R.id.btn_start);
        btnSetting.setOnClickListener(this);
        btnStart.setOnClickListener(this);
        UIEffect.createButtonEffect(btnSetting);
        UIEffect.createButtonEffect(btnStart);

        // Init animation
        Animation bgAnimation = AnimationUtils.loadAnimation(getActivity(), R.anim.light_rotate);
        imageLogoBg.startAnimation(bgAnimation);
        Animation logoAnimation = AnimationUtils.loadAnimation(getActivity(), R.anim.logo_pulse);
        imageLogo.startAnimation(logoAnimation);
        Animation pulseAnimation = AnimationUtils.loadAnimation(getActivity(), R.anim.button_pulse);
        btnStart.startAnimation(pulseAnimation);
        Animation playerAnimation = AnimationUtils.loadAnimation(getActivity(), R.anim.player_pulse);
        getView().findViewById(R.id.image_monkey).startAnimation(playerAnimation);

        // Init pop up
        UIEffect.createPopUpEffect(imageLogoBg, 1);
        UIEffect.createPopUpEffect(btnStart, 2);

        //Show local Notification
//        Notify.build(getActivity().getApplicationContext())
//                .setTitle("Hurray")
//                .setContent("Notification Works")
//                .setSmallIcon(R.drawable.banana)
//                .setLargeIcon(R.mipmap.ic_launcher)
//                .setColor(R.color.purple_500)
//                .show();
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.btn_setting) {
            getGameActivity().getSoundManager().playSound(MySoundEvent.BUTTON_CLICK);
            SettingDialog settingDialog = new SettingDialog(getGameActivity());
            showDialog(settingDialog);
        } else if (id == R.id.btn_start) {
            getGameActivity().getSoundManager().playSound(MySoundEvent.BUTTON_CLICK);
            mTransitionEffect.show();
        }
    }

    @Override
    public void onTransition() {
        getGameActivity().navigateToFragment(new MapFragment());
    }

    @Override
    public boolean onBackPressed() {
        ExitDialog exitDialog = new ExitDialog(getGameActivity()) {
            @Override
            public void exit() {
                getGameActivity().finish();
            }
        };
        showDialog(exitDialog);
        return true;
    }

}
