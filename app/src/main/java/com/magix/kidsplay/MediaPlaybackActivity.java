package com.magix.kidsplay;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.IBinder;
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
import android.widget.SeekBar;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.InputStream;
import java.util.ArrayList;

public class MediaPlaybackActivity extends Activity implements SurfaceHolder.Callback, PlaybackService.Listener {
    private String category;
    private ArrayList<String> uris;
    private ArrayList<String> names;
    private int position;
    private MediaPlayer player;
    private PlaybackService playbackService;
    private boolean serviceBound = false;
    private boolean activityResumed = false;
    private SurfaceView surface;
    private ImageView image;
    private TextView title;
    private LinearLayout controls;
    private SeekBar seekBar;
    private TextView playbackTime;
    private boolean userSeeking = false;
    private Handler handler = new Handler();
    private boolean slideshow = false;
    private boolean prepared = false;
    private ScreenTimeGuard timeGuard;
    private AudioManager audioManager;
    private boolean resumeOnFocus = false;
    private boolean audioFocusGranted = false;
    private boolean startWhenPrepared = false;
    private boolean resumeAfterPause = false;
    private float touchDownX;
    private float touchDownY;
    private AsyncTask<Void, Void, Bitmap> photoTask;
    private Bitmap currentPhoto;
    private int photoFailures = 0;
    private final Runnable progressTask = new Runnable() {
        public void run() {
            if (player != null && prepared && seekBar != null && !userSeeking) {
                try {
                    int duration = player.getDuration();
                    int current = player.getCurrentPosition();
                    if (duration > 0) seekBar.setProgress((int)((long)current * 1000L / duration));
                    if (playbackTime != null) playbackTime.setText(formatTime(current) + " / " + formatTime(duration));
                } catch (Exception ignored) { }
            }
            if (player != null && prepared) handler.postDelayed(this, 500L);
        }
    };
    private String formatTime(int milliseconds) {
        int total = Math.max(0, milliseconds / 1000);
        return String.format(java.util.Locale.US, "%d:%02d", total / 60, total % 60);
    }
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
        if ("photos".equals(category)) { buildPhoto(); openCurrent(); }
        else { buildPlayer(); if ("music".equals(category)) connectAudioService(); else openCurrent(); }
    }

    protected void onResume() {
        super.onResume();
        activityResumed = true;
        if ("music".equals(category) && playbackService != null) playbackService.stopBackgroundTimeGuard();
        if (timeGuard != null) timeGuard.onResume();
        if (resumeAfterPause && player != null && prepared && !ScreenTimeTracker.isLimitReached(this)) {
            // Returning from the background is a new playback attempt: do not
            // reuse a stale focus grant or start if the system denies focus.
            int focusResult = audioManager == null ? AudioManager.AUDIOFOCUS_REQUEST_FAILED
                    : audioManager.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC,
                            AudioManager.AUDIOFOCUS_GAIN);
            audioFocusGranted = focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            if (audioFocusGranted) {
                try { player.start(); }
                catch (Exception ignored) { }
            } else {
                android.widget.Toast.makeText(this, R.string.playback_error,
                        android.widget.Toast.LENGTH_LONG).show();
            }
        }
        resumeAfterPause = false;
    }
    protected void onPause() {
        activityResumed = false;
        if (timeGuard != null) timeGuard.onPause();
        if ("music".equals(category) && playbackService != null) {
            // Request accounting even while prepareAsync() is pending. The service
            // starts the tracker only after MediaPlayer is prepared and playing.
            if (player == null || !prepared) playbackService.startBackgroundTimeGuard();
            else try { if (player.isPlaying()) playbackService.startBackgroundTimeGuard(); } catch (Exception ignored) { }
        }
        if (!"music".equals(category) && player != null && prepared) try {
            resumeAfterPause = player.isPlaying();
            if (resumeAfterPause) player.pause();
        } catch (Exception ignored) { }
        super.onPause();
    }


    private void connectAudioService() {
        Intent intent = new Intent(this, PlaybackService.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
        else startService(intent);
        serviceBound = bindService(intent, audioConnection, Context.BIND_AUTO_CREATE);
    }

    private final ServiceConnection audioConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder binder) {
            playbackService = ((PlaybackService.LocalBinder)binder).getService();
            playbackService.setListener(MediaPlaybackActivity.this);
            if (activityResumed) {
                boolean wasTrackingInBackground = playbackService.isBackgroundTimeTracking();
                playbackService.stopBackgroundTimeGuard();
                // A sticky service may have been tracking before this Activity resumed.
                // stopBackgroundTimeGuard() owns the shared tracker, so restart the
                // foreground guard after handing ownership back.
                if (wasTrackingInBackground && timeGuard != null) timeGuard.onResume();
            } else playbackService.startBackgroundTimeGuard();
            if (!playbackService.hasQueue()) playbackService.playQueue(uris, names, position);
            else {
                position = playbackService.getPosition();
                player = playbackService.getPlayer();
                prepared = playbackService.isPrepared();
                if (position >= 0 && position < names.size()) title.setText(names.get(position));
                updatePlaybackProgress();
            }
        }
        public void onServiceDisconnected(ComponentName name) {
            playbackService = null; player = null; prepared = false;
        }
    };

    public void onTrackChanged(int index, String trackName, MediaPlayer current, boolean isPrepared) {
        position = index; player = current; prepared = isPrepared;
        if (title != null) title.setText(trackName);
        if (seekBar != null) seekBar.setProgress(0);
        if (playbackTime != null) playbackTime.setText("0:00 / 0:00");
        updatePlaybackProgress();
        showControls();
    }

    public void onTrackPrepared(MediaPlayer current) {
        player = current; prepared = true;
        updatePlaybackProgress();
        showControls();
    }

    public void onPlaybackError() {
        prepared = false; player = null;
        handler.removeCallbacks(progressTask);
        android.widget.Toast.makeText(this, R.string.playback_error, android.widget.Toast.LENGTH_LONG).show();
        finish();
    }

    private void buildPlayer() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(ThemeManager.palette(this).background);
        title = new TextView(this); title.setTextColor(0xffffffff); title.setTextSize(18); title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));
        surface = new SurfaceView(this); surface.getHolder().addCallback(this);
        root.addView(surface, new LinearLayout.LayoutParams(-1, 0, 1));
        controls = new LinearLayout(this); controls.setOrientation(LinearLayout.VERTICAL); controls.setGravity(Gravity.CENTER);
        seekBar = new SeekBar(this); seekBar.setMax(1000);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && player != null && prepared) {
                    try { if (playbackTime != null) playbackTime.setText(formatTime((int)((long)player.getDuration() * progress / 1000L)) + " / " + formatTime(player.getDuration())); } catch (Exception ignored) { }
                }
            }
            public void onStartTrackingTouch(SeekBar bar) { userSeeking = true; showControls(); }
            public void onStopTrackingTouch(SeekBar bar) {
                if (player != null && prepared) try { player.seekTo((int)((long)player.getDuration() * bar.getProgress() / 1000L)); } catch (Exception ignored) { }
                userSeeking = false; updatePlaybackProgress();
            }
        });
        controls.addView(seekBar, new LinearLayout.LayoutParams(-1, dp(32)));
        playbackTime = new TextView(this); playbackTime.setTextColor(0xffffffff); playbackTime.setTextSize(12); playbackTime.setGravity(Gravity.CENTER);
        controls.addView(playbackTime, new LinearLayout.LayoutParams(-1, dp(20)));
        LinearLayout buttons = new LinearLayout(this); buttons.setGravity(Gravity.CENTER);
        Button prev = button(R.string.previous); prev.setOnClickListener(v -> move(-1)); buttons.addView(prev);
        Button toggle = button(R.string.play_pause); toggle.setOnClickListener(v -> togglePlayback()); buttons.addView(toggle);
        Button next = button(R.string.next); next.setOnClickListener(v -> move(1)); buttons.addView(next);
        Button back = button(R.string.back); back.setOnClickListener(v -> finish()); buttons.addView(back);
        controls.addView(buttons, new LinearLayout.LayoutParams(-1, dp(56)));
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(108)));
        root.setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) showControls(); return true; });
        surface.setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) showControls(); return true; });
        title.setOnClickListener(v -> showControls());
        setContentView(root);
        showControls();
    }

    private void updatePlaybackProgress() {
        handler.removeCallbacks(progressTask);
        if (player != null && prepared) handler.post(progressTask);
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
            loadPhoto(position);
        } else if ("music".equals(category)) {
            if (playbackService != null) playbackService.playAt(position);
            return;
        } else {
            releasePlayer();
            player = new MediaPlayer();
            prepared = false;
            try {
                player.setAudioStreamType(AudioManager.STREAM_MUSIC);
                int focusResult = audioManager == null ? AudioManager.AUDIOFOCUS_REQUEST_FAILED
                        : audioManager.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
                audioFocusGranted = focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                startWhenPrepared = audioFocusGranted;
                if (!audioFocusGranted) {
                    player.release();
                    player = null;
                    android.widget.Toast.makeText(this, R.string.playback_error, android.widget.Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                if ("video".equals(category)) player.setDisplay(surface.getHolder());
                Uri uri = Uri.parse(uris.get(position));
                if ("file".equals(uri.getScheme())) player.setDataSource(uri.getPath());
                else player.setDataSource(this, uri);
                player.setOnPreparedListener(mp -> {
                    prepared = true;
                    if (audioFocusGranted && startWhenPrepared) {
                        try { mp.start(); startWhenPrepared = false; }
                        catch (Exception ignored) { }
                    }
                    updatePlaybackProgress();
                    showControls();
                });
                player.setOnCompletionListener(mp -> move(1));
                player.setOnErrorListener((mp, what, extra) -> { move(1); return true; });
                player.prepareAsync();
            } catch (Exception e) { move(1); }
        }
    }

    private void loadPhoto(final int requestedPosition) {
        if (photoTask != null) photoTask.cancel(true);
        photoTask = new AsyncTask<Void, Void, Bitmap>() {
            protected Bitmap doInBackground(Void... ignored) {
                Uri uri = Uri.parse(uris.get(requestedPosition));
                InputStream boundsStream = null;
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try {
                    boundsStream = getContentResolver().openInputStream(uri);
                    if (boundsStream == null) return null;
                    BitmapFactory.decodeStream(boundsStream, null, bounds);
                } catch (Exception e) {
                    return null;
                } finally {
                    if (boundsStream != null) try { boundsStream.close(); } catch (Exception ignoredClose) { }
                }
                if (isCancelled() || bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
                int targetWidth = Math.max(1, getResources().getDisplayMetrics().widthPixels);
                int targetHeight = Math.max(1, getResources().getDisplayMetrics().heightPixels - dp(112));
                int sample = 1;
                while (bounds.outWidth / (sample * 2) >= targetWidth
                        || bounds.outHeight / (sample * 2) >= targetHeight) sample *= 2;
                InputStream imageStream = null;
                try {
                    imageStream = getContentResolver().openInputStream(uri);
                    if (imageStream == null || isCancelled()) return null;
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = sample;
                    options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                    return BitmapFactory.decodeStream(imageStream, null, options);
                } catch (OutOfMemoryError memory) {
                    return null;
                } catch (Exception e) {
                    return null;
                } finally {
                    if (imageStream != null) try { imageStream.close(); } catch (Exception ignoredClose) { }
                }
            }

            protected void onPostExecute(Bitmap bitmap) {
                if (isFinishing() || requestedPosition != position) {
                    if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
                    return;
                }
                photoTask = null;
                if (bitmap == null) {
                    photoFailures++;
                    if (photoFailures >= uris.size()) {
                        slideshow = false;
                        handler.removeCallbacks(slideTask);
                        if (currentPhoto != null && !currentPhoto.isRecycled()) currentPhoto.recycle();
                        currentPhoto = null;
                        image.setImageDrawable(null);
                        android.widget.Toast.makeText(MediaPlaybackActivity.this, R.string.photo_load_failed, android.widget.Toast.LENGTH_LONG).show();
                    } else {
                        move(1);
                    }
                    return;
                }
                photoFailures = 0;
                Bitmap previous = currentPhoto;
                currentPhoto = bitmap;
                image.setImageBitmap(bitmap);
                if (previous != null && previous != bitmap && !previous.isRecycled()) previous.recycle();
            }
        };
        photoTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private void move(int delta) {
        showControls();
        if ("music".equals(category) && playbackService != null) { playbackService.skip(delta); return; }
        position = (position + delta + uris.size()) % uris.size(); openCurrent();
    }
    private void togglePlayback() {
        showControls();
        if ("music".equals(category) && playbackService != null) { playbackService.togglePlayback(); return; }
        if (player == null || !prepared) return;
        try {
            if (player.isPlaying()) {
                player.pause();
                resumeOnFocus = false;
            } else {
                // Manual resume after permanent focus loss must request focus again.
                resumeOnFocus = false;
                startWhenPrepared = false;
                int focusResult = audioManager == null ? AudioManager.AUDIOFOCUS_REQUEST_FAILED
                        : audioManager.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC,
                                AudioManager.AUDIOFOCUS_GAIN);
                audioFocusGranted = focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                if (audioFocusGranted) player.start();
            }
        } catch (Exception ignored) { }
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
        if ("music".equals(category)) {
            prepared = false;
            handler.removeCallbacks(progressTask);
            if (playbackService != null && isFinishing()) playbackService.stopPlayback();
            player = null;
            return;
        }
        if (audioManager != null) try { audioManager.abandonAudioFocus(audioFocusListener); } catch (Exception ignored) { }
        audioFocusGranted = false;
        startWhenPrepared = false;
        resumeOnFocus = false;
        prepared = false;
        handler.removeCallbacks(progressTask);
        if (seekBar != null) seekBar.setProgress(0);
        if (playbackTime != null) playbackTime.setText("0:00 / 0:00");
        if (player != null) { try { player.stop(); } catch (Exception ignored) { } player.release(); player = null; }
    }
    protected void onDestroy() {
        handler.removeCallbacks(slideTask);
        handler.removeCallbacks(progressTask);
        handler.removeCallbacks(hideControlsTask);
        if (photoTask != null) photoTask.cancel(true);
        if (currentPhoto != null && !currentPhoto.isRecycled()) currentPhoto.recycle();
        currentPhoto = null;
        if ("music".equals(category)) {
            if (playbackService != null) playbackService.setListener(null);
            if (serviceBound) try { unbindService(audioConnection); } catch (Exception ignored) { }
            if (isFinishing()) stopService(new Intent(this, PlaybackService.class));
        }
        releasePlayer();
        super.onDestroy();
    }

    private final AudioManager.OnAudioFocusChangeListener audioFocusListener = new AudioManager.OnAudioFocusChangeListener() {
        public void onAudioFocusChange(int change) {
            if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT || change == AudioManager.AUDIOFOCUS_LOSS) {
                boolean transientLoss = change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT;
                boolean wasPlaying = false;
                if (player != null && prepared) try { wasPlaying = player.isPlaying(); } catch (Exception ignored) { }
                resumeOnFocus = transientLoss && (wasPlaying || (!prepared && startWhenPrepared));
                if (!transientLoss) startWhenPrepared = false;
                audioFocusGranted = false;
                if (wasPlaying) try { player.pause(); } catch (Exception ignored) { }
            } else if (change == AudioManager.AUDIOFOCUS_GAIN) {
                audioFocusGranted = true;
                if (player != null && prepared) {
                    try {
                        player.setVolume(1.0f, 1.0f);
                        if (resumeOnFocus) player.start();
                    } catch (Exception ignored) { }
                    resumeOnFocus = false;
                } else if (!prepared && resumeOnFocus) {
                    startWhenPrepared = true;
                    resumeOnFocus = false;
                }
            } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                if (player != null && prepared) try { player.setVolume(0.2f, 0.2f); } catch (Exception ignored) { }
            }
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
