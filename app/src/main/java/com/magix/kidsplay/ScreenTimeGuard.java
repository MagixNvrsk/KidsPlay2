package com.magix.kidsplay;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Handler;

public final class ScreenTimeGuard {
    private final Activity activity;
    private final Handler handler = new Handler();
    private boolean dialogShown = false;
    private final Runnable checker = new Runnable() {
        public void run() {
            if (activity.isFinishing()) return;
            if (ScreenTimeTracker.isLimitReached(activity)) {
                ScreenTimeTracker.stop(activity);
                if (!dialogShown) {
                    dialogShown = true;
                    new AlertDialog.Builder(activity)
                        .setMessage(R.string.time_finished)
                        .setCancelable(false)
                        .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) { activity.finish(); }
                        })
                        .setNeutralButton(R.string.parent_mode, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                activity.startActivity(new Intent(activity, ParentSetupActivity.class));
                            }
                        }).show();
                }
            } else {
                long remaining = ScreenTimeTracker.millisUntilLimit(activity);
                handler.postDelayed(this, ScreenTimeMath.nextCheckDelayMillis(remaining));
            }
        }
    };

    public ScreenTimeGuard(Activity activity) { this.activity = activity; }
    public void onResume() {
        handler.removeCallbacks(checker);
        dialogShown = false;
        if (ScreenTimeTracker.start(activity)) {
            long remaining = ScreenTimeTracker.millisUntilLimit(activity);
            handler.postDelayed(checker, ScreenTimeMath.nextCheckDelayMillis(remaining));
        } else checker.run();
    }
    public void onPause() {
        handler.removeCallbacks(checker);
        ScreenTimeTracker.stop(activity);
    }
}
