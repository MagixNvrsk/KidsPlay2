package com.magix.kidsplay;

import android.app.Activity;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.MotionEvent;
import android.view.animation.AlphaAnimation;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.BitmapFactory;
import java.util.ArrayList;

public class MediaPlaybackActivity extends Activity implements SurfaceHolder.Callback {
    private String category;
    private ArrayList<String> uris;
    private ArrayList<String> names;
    private int position;
    private MediaPlayer player;
    private SurfaceView surface;
    private ImageView image;
    private TextView title;
    private LinearLayout controls;
    private Handler handler = new Handler();
    private boolean slideshow = false;
    private boolean prepared = false;
    private ScreenTimeGuard timeGuard;
    private AudioManager audioManager;
    private boolean resumeOnFocus = false;
    private boolean resumeAfterPause = false;
    private float touchDownX;
    private float touchDownY;
    private final Runnable hideControlsTask = new Runnable() { public void run() { hideControls(); } };
    private final Runnable finishHideControlsTask = new Runnable() { public void run() { if (controls != null) controls.setVisibility(View.GONE); } };

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    public void onCreate(Bundle state) {
        super.onCreate(state);
        timeGuard = new ScreenTimeGuard(this);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        category = getIntent().getStringExtra("category");
        uris = getIntent().getStringArrayListExtra("uris");
        names = getIntent().getStringArrayListExtra("names");
        position = getIntent().getIntExtra("position", 0);
        if (uris == null || uris.size() == 0) { finish(); return; }
        if ("photos".equals(category)) buildPhoto(); else buildPlayer();
        openCurrent();
    }

    protected void onResume() {
        super.onResume();
        if (timeGuard != null) timeGuard.onResume();
        if (resumeAfterPause && player != null && prepared && !ScreenTimeTracker.isLimitReached(this)) {
            try { player.start(); } catch (Exception ignored) { }
        }
        resumeAfterPause = false;
    }
    protected void onPause() {
        if (timeGuard != null) timeGuard.onPause();
        if (player != null && prepared) try {
            resumeAfterPause = player.isPlaying();
            if (resumeAfterPause) player.pause();
        } catch (Exception ignored) { }
        super.onPause();
    }

    private void buildPlayer() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(ThemeManager.palette(this).background);
        title = new TextView(this); title.setTextColor(0xffffffff); title.setTextSize(18); title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));
        surface = new SurfaceView(this); surface.getHolder().addCallback(this);
        root.addView(surface, new LinearLayout.LayoutParams(-1, 0, 1));
        controls = new LinearLayout(this); controls.setGravity(Gravity.CENTER);
        Button prev = button(R.string.previous); prev.setOnClickListener(v -> move(-1)); controls.addView(prev);
        Button toggle = button(R.string.play_pause); toggle.setOnClickListener(v -> togglePlayback()); controls.addView(toggle);
        Button next = button(R.string.next); next.setOnClickListener(v -> move(1)); controls.addView(next);
        Button back = button(R.string.back); back.setOnClickListener(v -> finish()); controls.addView(back);
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(64)));
        root.setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) showControls(); return true; });
        surface.setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) showControls(); return true; });
        title.setOnClickListener(v -> showControls());
        setContentView(root);
        showControls();
    }

    private void buildPhoto() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(ThemeManager.palette(this).background);
        title = new TextView(this); title.setTextColor(0xffffffff); title.setTextSize(18); title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));
        image = new ImageView(this); image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(image, new LinearLayout.LayoutParams(-1, 0, 1));
        controls = new LinearLayout(this); controls.setGravity(Gravity.CENTER);
        Button prev = button(R.string.previous); prev.setOnClickListener(v -> move(-1)); controls.addView(prev);
        Button slide = button(R.string.slideshow); slide.setOnClickListener(v -> toggleSlideshow()); controls.addView(slide);
        Button next = button(R.string.next); next.setOnClickListener(v -> move(1)); controls.addView(next);
        Button back = button(R.string.back); back.setOnClickListener(v -> finish()); controls.addView(back);
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(64)));
        root.setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) showControls(); return true; });
        image.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                touchDownX = event.getX();
                touchDownY = event.getY();
                showControls();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getX() - touchDownX;
                float dy = event.getY() - touchDownY;
                if (Math.abs(dx) >= dp(60) && Math.abs(dx) > Math.abs(dy) * 1.25f) {
                    move(dx < 0 ? 1 : -1);
                } else {
                    showControls();
                }
                return true;
            }
            return true;
        });
        title.setOnClickListener(v -> showControls());
        setContentView(root);
        showControls();
    }

    private Button button(int text) {
        Button b = new Button(this); b.setText(text); b.setTextSize(16); return b;
    }

    private void openCurrent() {
        if (position < 0) position = uris.size() - 1;
        if (position >= uris.size()) position = 0;
        title.setText(names.get(position));
        if ("photos".equals(category)) {
            try {
                android.graphics.BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = 2;
                image.setImageBitmap(BitmapFactory.decodeStream(getContentResolver().openInputStream(Uri.parse(uris.get(position))), null, options));
            } catch (Exception e) { move(1); }
        } else {
            releasePlayer();
            player = new MediaPlayer();
            prepared = false;
            try {
                player.setAudioStreamType(AudioManager.STREAM_MUSIC);
                if (audioManager != null) audioManager.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
                if ("video".equals(category)) player.setDisplay(surface.getHolder());
                Uri uri = Uri.parse(uris.get(position));
                if ("file".equals(uri.getScheme())) player.setDataSource(uri.getPath());
                else player.setDataSource(this, uri);
                player.setOnPreparedListener(mp -> { prepared = true; mp.start(); showControls(); });
                player.setOnCompletionListener(mp -> move(1));
                player.setOnErrorListener((mp, what, extra) -> { move(1); return true; });
                player.prepareAsync();
            } catch (Exception e) { move(1); }
        }
    }

    private void move(int delta) { showControls(); position = (position + delta + uris.size()) % uris.size(); openCurrent(); }
    private void togglePlayback() {
        showControls();
        if (player == null || !prepared) return;
        try { if (player.isPlaying()) player.pause(); else player.start(); } catch (Exception ignored) { }
    }
    private void toggleSlideshow() {
        showControls();
        slideshow = !slideshow;
        handler.removeCallbacks(slideTask);
        if (slideshow) handler.postDelayed(slideTask, slideshowIntervalMs());
    }
    private Runnable slideTask = new Runnable() {
        public void run() { if (slideshow) { move(1); handler.postDelayed(this, slideshowIntervalMs()); } }
    };

    private long slideshowIntervalMs() {
        int seconds = getSharedPreferences("kidsplay_parent", MODE_PRIVATE).getInt("slideshow_interval_seconds", 5);
        if (seconds != 3 && seconds != 5 && seconds != 10 && seconds != 15) seconds = 5;
        return seconds * 1000L;
    }

    private void releasePlayer() {
        if (audioManager != null) try { audioManager.abandonAudioFocus(audioFocusListener); } catch (Exception ignored) { }
        prepared = false;
        if (player != null) { try { player.stop(); } catch (Exception ignored) { } player.release(); player = null; }
    }
    protected void onDestroy() { handler.removeCallbacks(slideTask); handler.removeCallbacks(hideControlsTask); releasePlayer(); super.onDestroy(); }

    private final AudioManager.OnAudioFocusChangeListener audioFocusListener = new AudioManager.OnAudioFocusChangeListener() {
        public void onAudioFocusChange(int change) {
            if (player == null || !prepared) return;
            try {
                if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT || change == AudioManager.AUDIOFOCUS_LOSS) {
                    resumeOnFocus = player.isPlaying(); if (resumeOnFocus) player.pause();
                } else if (change == AudioManager.AUDIOFOCUS_GAIN) {
                    player.setVolume(1.0f, 1.0f); if (resumeOnFocus) player.start(); resumeOnFocus = false;
                } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) player.setVolume(0.2f, 0.2f);
            } catch (Exception ignored) { }
        }
    };

    private void showControls() {
        if (controls == null) return;
        handler.removeCallbacks(hideControlsTask);
        handler.removeCallbacks(finishHideControlsTask);
        controls.setVisibility(View.VISIBLE); controls.clearAnimation();
        AlphaAnimation fade = new AlphaAnimation(0.0f, 1.0f); fade.setDuration(220L); controls.startAnimation(fade);
        handler.postDelayed(hideControlsTask, 4000L);
    }

    private void hideControls() {
        if (controls == null) return;
        handler.removeCallbacks(finishHideControlsTask);
        AlphaAnimation fade = new AlphaAnimation(1.0f, 0.0f); fade.setDuration(220L); fade.setFillAfter(true);
        controls.startAnimation(fade);
        handler.postDelayed(finishHideControlsTask, 230L);
    }
    public void surfaceCreated(SurfaceHolder holder) {
        if ("video".equals(category) && player != null) {
            try { player.setDisplay(holder); } catch (Exception ignored) { }
        }
    }
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if ("video".equals(category) && player != null) try { player.setDisplay(holder); } catch (Exception ignored) { }
    }
    public void surfaceDestroyed(SurfaceHolder holder) { if (player != null && "video".equals(category)) try { player.setDisplay(null); } catch (Exception ignored) { } }
}
