package com.magix.kidsplay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import org.json.JSONArray;
import org.json.JSONException;
import java.util.ArrayList;

public class PlaybackService extends Service implements MediaPlayer.OnPreparedListener,
        MediaPlayer.OnCompletionListener, MediaPlayer.OnErrorListener,
        AudioManager.OnAudioFocusChangeListener {
    private static final String STATE_PREFS = "kidsplay_playback_state";
    private static final String KEY_URIS = "queue_uris";
    private static final String KEY_NAMES = "queue_names";
    private static final String KEY_INDEX = "queue_index";
    private static final String KEY_POSITION = "queue_position";

    public interface Listener {
        void onTrackChanged(int index, String name, MediaPlayer player, boolean prepared);
        void onTrackPrepared(MediaPlayer player);
        void onPlaybackError();
    }

    private final IBinder binder = new LocalBinder();
    private final ArrayList<String> uris = new ArrayList<String>();
    private final ArrayList<String> names = new ArrayList<String>();
    private MediaPlayer player;
    private AudioManager audioManager;
    private Listener listener;
    private int index;
    private int pendingSeekPosition;
    private boolean restorePending;
    private boolean prepared;
    private boolean resumeOnFocus;
    private boolean audioFocusGranted;
    private boolean startWhenPrepared;
    private int consecutiveFailures;
    private boolean backgroundTimeTracking;
    private boolean backgroundTimeRequested;
    private final Handler backgroundTimeHandler = new Handler();
    private final Handler stateHandler = new Handler();
    private final Runnable savePositionTask = new Runnable() {
        public void run() {
            if (player != null && prepared) {
                try {
                    if (player.isPlaying()) persistState();
                } catch (Exception ignored) { }
                stateHandler.postDelayed(this, 1000L);
            }
        }
    };
    private final Runnable backgroundTimeCheck = new Runnable() {
        public void run() {
            if (ScreenTimeTracker.isLimitReached(PlaybackService.this)) {
                stopPlayback();
            } else {
                long remaining = ScreenTimeTracker.millisUntilLimit(PlaybackService.this);
                backgroundTimeHandler.postDelayed(this, ScreenTimeMath.nextCheckDelayMillis(remaining));
            }
        }
    };

    public final class LocalBinder extends Binder {
        public PlaybackService getService() { return PlaybackService.this; }
    }

    public void onCreate() {
        super.onCreate();
        audioManager = (AudioManager)getSystemService(AUDIO_SERVICE);
        createNotificationChannel();
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(41, buildNotification("Воспроизведение музыки"));
        // A sticky restart has no launching Activity yet; restored playback is background playback.
        if (intent == null) backgroundTimeRequested = true;
        if (uris.isEmpty()) restoreSavedQueue();
        return START_STICKY;
    }

    public IBinder onBind(Intent intent) { return binder; }

    public void setListener(Listener value) { listener = value; }

    public void startBackgroundTimeGuard() {
        backgroundTimeRequested = true;
        startBackgroundTimeTrackingIfReady();
    }

    private void startBackgroundTimeTrackingIfReady() {
        if (backgroundTimeTracking || !BackgroundTimePolicy.shouldTrack(
                backgroundTimeRequested, player != null, prepared, isPlayerPlaying())) return;
        if (ScreenTimeTracker.start(this)) {
            backgroundTimeTracking = true;
            long remaining = ScreenTimeTracker.millisUntilLimit(this);
            backgroundTimeHandler.removeCallbacks(backgroundTimeCheck);
            backgroundTimeHandler.postDelayed(backgroundTimeCheck,
                ScreenTimeMath.nextCheckDelayMillis(remaining));
        } else stopPlayback();
    }

    private boolean isPlayerPlaying() {
        if (player == null || !prepared) return false;
        try { return player.isPlaying(); } catch (Exception ignored) { return false; }
    }

    /** Stop charging time while playback is paused, but retain the background request. */
    private void pauseBackgroundTimeTracking() {
        backgroundTimeHandler.removeCallbacks(backgroundTimeCheck);
        if (backgroundTimeTracking) {
            backgroundTimeTracking = false;
            ScreenTimeTracker.stop(this);
        }
    }

    public void stopBackgroundTimeGuard() {
        backgroundTimeRequested = false;
        pauseBackgroundTimeTracking();
    }

    public boolean hasQueue() { return !uris.isEmpty(); }
    public boolean isBackgroundTimeTracking() { return backgroundTimeTracking; }
    public int getPosition() { return index; }
    public MediaPlayer getPlayer() { return player; }
    public boolean isPrepared() { return prepared; }

    public void playQueue(ArrayList<String> newUris, ArrayList<String> newNames, int start) {
        uris.clear();
        names.clear();
        if (newUris != null) uris.addAll(newUris);
        if (newNames != null) names.addAll(newNames);
        if (uris.isEmpty()) { stopPlayback(); return; }
        index = ((start % uris.size()) + uris.size()) % uris.size();
        pendingSeekPosition = 0;
        restorePending = false;
        persistState();
        playAt(index);
    }

    public void playAt(int requested) {
        if (uris.isEmpty()) return;
        index = ((requested % uris.size()) + uris.size()) % uris.size();
        if (!restorePending) pendingSeekPosition = 0;
        consecutiveFailures = 0;
        // Release the previous track before persisting the new index; otherwise
        // its playback position could be stored against the next track.
        releasePlayer();
        persistState();
        openWithFallback(0);
    }

    private void openWithFallback(int attempted) {
        releasePlayer();
        if (attempted >= uris.size()) {
            clearSavedState();
            uris.clear();
            names.clear();
            if (listener != null) listener.onPlaybackError();
            stopForegroundCompat();
            stopSelf();
            return;
        }
        final int failedBefore = attempted;
        try {
            player = new MediaPlayer();
            player.setAudioStreamType(AudioManager.STREAM_MUSIC);
            int focusResult = audioManager == null ? AudioManager.AUDIOFOCUS_REQUEST_FAILED
                    : audioManager.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
            audioFocusGranted = focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            startWhenPrepared = audioFocusGranted;
            if (!audioFocusGranted) {
                if (listener != null) listener.onPlaybackError();
                stopPlayback();
                return;
            }
            Uri uri = Uri.parse(uris.get(index));
            if ("file".equals(uri.getScheme())) player.setDataSource(uri.getPath());
            else player.setDataSource(this, uri);
            player.setOnPreparedListener(this);
            player.setOnCompletionListener(this);
            player.setOnErrorListener(this);
            prepared = false;
            if (listener != null) listener.onTrackChanged(index, trackName(index), player, false);
            updateNotification(trackName(index));
            player.prepareAsync();
        } catch (Exception error) {
            pendingSeekPosition = 0;
            restorePending = false;
            index = (index + 1) % uris.size();
            consecutiveFailures = failedBefore + 1;
            persistState();
            openWithFallback(failedBefore + 1);
        }
    }

    private String trackName(int at) {
        return at >= 0 && at < names.size() ? names.get(at) : "Музыка";
    }

    public void onPrepared(MediaPlayer mp) {
        if (mp != player) return;
        prepared = true;
        try {
            if (pendingSeekPosition > 0) {
                int duration = mp.getDuration();
                mp.seekTo(duration > 0 ? Math.min(pendingSeekPosition, duration) : pendingSeekPosition);
            }
            pendingSeekPosition = 0;
            restorePending = false;
            if (audioFocusGranted && startWhenPrepared) {
                mp.start();
                startWhenPrepared = false;
            }
        } catch (Exception ignored) { }
        stateHandler.removeCallbacks(savePositionTask);
        stateHandler.postDelayed(savePositionTask, 1000L);
        if (listener != null) listener.onTrackPrepared(mp);
        // If the Activity was backgrounded while prepareAsync() was pending,
        // begin accounting as soon as the player actually starts.
        startBackgroundTimeTrackingIfReady();
    }

    public void onCompletion(MediaPlayer mp) {
        if (mp == player && !uris.isEmpty()) {
            consecutiveFailures = 0;
            index = (index + 1) % uris.size();
            playAt(index);
        }
    }

    public boolean onError(MediaPlayer mp, int what, int extra) {
        if (mp == player && !uris.isEmpty()) {
            consecutiveFailures++;
            pendingSeekPosition = 0;
            restorePending = false;
            if (consecutiveFailures >= uris.size()) {
                clearSavedState();
                if (listener != null) listener.onPlaybackError();
                stopPlayback();
            } else {
                index = (index + 1) % uris.size();
                persistState();
                openWithFallback(consecutiveFailures);
            }
        }
        return true;
    }

    public void skip(int delta) {
        if (!uris.isEmpty()) playAt(index + delta);
    }

    public void togglePlayback() {
        if (player == null || !prepared) return;
        try {
            if (player.isPlaying()) {
                player.pause();
                resumeOnFocus = false;
                startWhenPrepared = false;
                pauseBackgroundTimeTracking();
                persistState();
            } else {
                // A permanent focus loss clears our grant. A deliberate Play tap
                // is a new request and must not depend on a future focus-gain callback.
                resumeOnFocus = false;
                startWhenPrepared = false;
                int focusResult = audioManager == null ? AudioManager.AUDIOFOCUS_REQUEST_FAILED
                        : audioManager.requestAudioFocus(this, AudioManager.STREAM_MUSIC,
                                AudioManager.AUDIOFOCUS_GAIN);
                audioFocusGranted = focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                if (audioFocusGranted) {
                    player.start();
                    stateHandler.removeCallbacks(savePositionTask);
                    stateHandler.postDelayed(savePositionTask, 1000L);
                    startBackgroundTimeTrackingIfReady();
                }
            }
        } catch (Exception ignored) { }
    }

    public void stopPlayback() {
        stopBackgroundTimeGuard();
        stateHandler.removeCallbacks(savePositionTask);
        releasePlayer();
        uris.clear();
        names.clear();
        clearSavedState();
        stopForegroundCompat();
        stopSelf();
    }

    private void releasePlayer() {
        prepared = false;
        startWhenPrepared = false;
        resumeOnFocus = false;
        stateHandler.removeCallbacks(savePositionTask);
        if (player != null) {
            try { player.setOnPreparedListener(null); player.setOnCompletionListener(null); player.setOnErrorListener(null); player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
    }

    private void persistState() {
        if (uris.isEmpty()) return;
        JSONArray uriArray = new JSONArray();
        JSONArray nameArray = new JSONArray();
        for (int i = 0; i < uris.size(); i++) {
            uriArray.put(uris.get(i));
            nameArray.put(i < names.size() ? names.get(i) : "");
        }
        int savedPosition = pendingSeekPosition;
        if (player != null && prepared) {
            try { savedPosition = player.getCurrentPosition(); } catch (Exception ignored) { }
        }
        SharedPreferences.Editor editor = getSharedPreferences(STATE_PREFS, MODE_PRIVATE).edit();
        editor.putString(KEY_URIS, uriArray.toString());
        editor.putString(KEY_NAMES, nameArray.toString());
        editor.putInt(KEY_INDEX, index);
        editor.putInt(KEY_POSITION, Math.max(0, savedPosition));
        editor.apply();
    }

    private void restoreSavedQueue() {
        SharedPreferences prefs = getSharedPreferences(STATE_PREFS, MODE_PRIVATE);
        String savedUris = prefs.getString(KEY_URIS, null);
        if (savedUris == null || savedUris.length() == 0) return;
        try {
            JSONArray uriArray = new JSONArray(savedUris);
            JSONArray nameArray = new JSONArray(prefs.getString(KEY_NAMES, "[]"));
            for (int i = 0; i < uriArray.length(); i++) {
                String uri = uriArray.optString(i, "");
                if (uri.length() > 0) {
                    uris.add(uri);
                    names.add(i < nameArray.length() ? nameArray.optString(i, "Музыка") : "Музыка");
                }
            }
            if (uris.isEmpty()) { clearSavedState(); return; }
            index = prefs.getInt(KEY_INDEX, 0);
            index = ((index % uris.size()) + uris.size()) % uris.size();
            pendingSeekPosition = Math.max(0, prefs.getInt(KEY_POSITION, 0));
            restorePending = true;
            openWithFallback(0);
        } catch (JSONException error) {
            clearSavedState();
            uris.clear();
            names.clear();
        }
    }

    private void clearSavedState() {
        getSharedPreferences(STATE_PREFS, MODE_PRIVATE).edit()
            .remove(KEY_URIS).remove(KEY_NAMES).remove(KEY_INDEX).remove(KEY_POSITION).apply();
    }

    public void onAudioFocusChange(int change) {
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            boolean transientLoss = change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT;
            boolean wasPlaying = isPlayerPlaying();
            resumeOnFocus = transientLoss && (wasPlaying || (!prepared && startWhenPrepared));
            if (!transientLoss) startWhenPrepared = false;
            audioFocusGranted = false;
            if (wasPlaying) {
                try {
                    player.pause();
                    pauseBackgroundTimeTracking();
                    persistState();
                } catch (Exception ignored) { }
            }
        } else if (change == AudioManager.AUDIOFOCUS_GAIN) {
            audioFocusGranted = true;
            if (prepared && player != null) {
                try {
                    player.setVolume(1f, 1f);
                    if (resumeOnFocus) {
                        player.start();
                        startBackgroundTimeTrackingIfReady();
                    }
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

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel("kidsplay_music", "Музыка", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification(String text) {
        Intent open = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getActivity(this, 0, open, flags);
        if (Build.VERSION.SDK_INT >= 26) {
            return new Notification.Builder(this, "kidsplay_music")
                .setContentTitle("KidsPlay").setContentText(text)
                .setSmallIcon(android.R.drawable.ic_media_play).setContentIntent(pending)
                .setOngoing(true).build();
        }
        return new Notification.Builder(this)
            .setContentTitle("KidsPlay").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_media_play).setContentIntent(pending)
            .setOngoing(true).build();
    }

    private void updateNotification(String text) {
        NotificationManager manager = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(41, buildNotification(text));
    }

    private void stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
        if (audioManager != null) try { audioManager.abandonAudioFocus(this); } catch (Exception ignored) { }
    }

    public void onDestroy() {
        stopBackgroundTimeGuard();
        persistState();
        stateHandler.removeCallbacks(savePositionTask);
        releasePlayer();
        stopForegroundCompat();
        super.onDestroy();
    }
}