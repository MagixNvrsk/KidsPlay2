package com.magix.kidsplay;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.animation.ScaleAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int REQUEST_FIRST_SETUP = 701;
    private boolean setupInProgress;
    private ScreenTimeGuard timeGuard;
    private String appliedTheme;
    private boolean appliedImmersive;
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        timeGuard = new ScreenTimeGuard(this);
        appliedTheme = ThemeManager.current(this);
        appliedImmersive = getSharedPreferences("kidsplay_parent", MODE_PRIVATE).getBoolean("immersive", true);
        if (appliedImmersive) {
            getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN,
                    android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        ThemeManager.Palette palette = ThemeManager.palette(this);
        root.setBackgroundColor(palette.background);

        TextView title = new TextView(this);
        title.setText(getString(R.string.app_name));
        title.setTextColor(Color.WHITE);
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(72)));

        addTile(root, R.string.video, palette.primary, "video");
        addTile(root, R.string.music, palette.secondary, "music");
        addTile(root, R.string.photos, palette.accent, "photos");

        Button parents = new Button(this);
        parents.setText(R.string.parent_mode);
        parents.setTextSize(16);
        parents.setTransformationMethod(null);
        parents.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                startActivity(new Intent(MainActivity.this, ParentSetupActivity.class));
            }
        });
        LinearLayout.LayoutParams parentParams = new LinearLayout.LayoutParams(-1, dp(54));
        parentParams.topMargin = dp(18);
        root.addView(parents, parentParams);
        setContentView(root);
        launchFirstSetupIfNeeded();
    }

    private void launchFirstSetupIfNeeded() {
        if (getSharedPreferences("kidsplay_parent", MODE_PRIVATE).contains("pin_hash") || setupInProgress) return;
        setupInProgress = true;
        startActivityForResult(new Intent(this, ParentSetupActivity.class), REQUEST_FIRST_SETUP);
    }

    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_FIRST_SETUP) {
            setupInProgress = false;
            launchFirstSetupIfNeeded();
        }
    }

    protected void onResume() {
        super.onResume();
        launchFirstSetupIfNeeded();
        if (timeGuard != null) timeGuard.onResume();
        String theme = ThemeManager.current(this);
        boolean immersive = getSharedPreferences("kidsplay_parent", MODE_PRIVATE).getBoolean("immersive", true);
        if (!theme.equals(appliedTheme) || immersive != appliedImmersive) recreate();
    }
    protected void onPause() { if (timeGuard != null) timeGuard.onPause(); super.onPause(); }

    private void addTile(LinearLayout root, int label, int color, final String category) {
        Button tile = new Button(this);
        tile.setText(getString(label));
        tile.setTextSize(26);
        tile.setTextColor(Color.WHITE);
        tile.setTransformationMethod(null);
        tile.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tile.setBackgroundColor(color);
        tile.setMinHeight(dp(72));
        ScaleAnimation pulse = new ScaleAnimation(0.985f, 1.0f, 0.985f, 1.0f, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
        pulse.setDuration(1100L); pulse.setRepeatMode(Animation.REVERSE); pulse.setRepeatCount(Animation.INFINITE); tile.startAnimation(pulse);
        tile.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                Intent intent = new Intent(MainActivity.this, MediaBrowserActivity.class);
                intent.putExtra("category", category);
                startActivity(intent);
            }
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(88));
        params.topMargin = dp(12);
        root.addView(tile, params);
    }
}
