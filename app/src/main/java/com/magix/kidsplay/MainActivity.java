package com.magix.kidsplay;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Minimal API-13-compatible entry screen.
 * Feature screens are intentionally added in later implementation steps.
 */
public class MainActivity extends Activity {
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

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
        root.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(72)));

        addTile(root, R.string.video, Color.rgb(27, 105, 154));
        addTile(root, R.string.music, Color.rgb(35, 133, 119));
        addTile(root, R.string.photos, Color.rgb(111, 77, 151));

        setContentView(root);
    }

    private void addTile(LinearLayout root, int label, int color) {
        Button tile = new Button(this);
        tile.setText(getString(label));
        tile.setTextSize(26);
        tile.setTextColor(Color.WHITE);
        tile.setAllCaps(false);
        tile.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tile.setBackgroundColor(color);
        tile.setMinHeight(dp(72));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                // Player and gallery destinations are implemented in later steps.
            }
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(88));
        params.topMargin = dp(12);
        root.addView(tile, params);
    }
}
