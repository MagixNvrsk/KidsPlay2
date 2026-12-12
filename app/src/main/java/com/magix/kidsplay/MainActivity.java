package com.magix.kidsplay;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {\n    private ScreenTimeGuard timeGuard;
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);\n        timeGuard = new ScreenTimeGuard(this);
        if (getSharedPreferences("kidsplay_parent", MODE_PRIVATE).getBoolean("immersive", true)) {
            getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN,
                    android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        root.setBackgroundColor(Color.rgb(16, 26, 53));

        TextView title = new TextView(this);
        title.setText(getString(R.string.app_name));
        title.setTextColor(Color.WHITE);
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(72)));

        addTile(root, R.string.video, Color.rgb(27, 105, 154), "video");
        addTile(root, R.string.music, Color.rgb(35, 133, 119), "music");
        addTile(root, R.string.photos, Color.rgb(111, 77, 151), "photos");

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
    }

    protected void onResume() { super.onResume(); if (timeGuard != null) timeGuard.onResume(); }\n    protected void onPause() { if (timeGuard != null) timeGuard.onPause(); super.onPause(); }\n\n    private void addTile(LinearLayout root, int label, int color, final String category) {
        Button tile = new Button(this);
        tile.setText(getString(label));
        tile.setTextSize(26);
        tile.setTextColor(Color.WHITE);
        tile.setTransformationMethod(null);
        tile.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tile.setBackgroundColor(color);
        tile.setMinHeight(dp(72));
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
