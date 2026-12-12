package com.magix.kidsplay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import java.util.ArrayList;

public class PlaybackService extends Service implements MediaPlayer.OnPreparedListener,
        MediaPlayer.OnCompletionListener, MediaPlayer.OnErrorListener,
        AudioManager.OnAudioFocusChangeListener {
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
    private boolean prepared;
    private boolean resumeOnFocus;
    private int consecutiveFailures;
    private boolean backgroundTimeTracking;
    private final Handler backgroundTimeHandler = new Handler();
    private final Runnable backgroundTimeCheck = new Runnable() {
        public void run() {
            if (ScreenTimeTracker.isLimitReached(PlaybackService.this)) {
                stopPlayback();
            } else {
                backgroundTimeHandler.postDelayed(this, 1000L);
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
        return START_NOT_STICKY;
    }

    public IBinder onBind(Intent intent) { return binder; }

    public void setListener(Listener value) { listener = value; }

    public void startBackgroundTimeGuard() {
        if (backgroundTimeTracking) return;
        if (player != null && prepared) {
            if (ScreenTimeTracker.start(this)) {
                backgroundTimeTracking = true;
                backgroundTimeHandler.postDelayed(backgroundTimeCheck, 1000L);
            } else stopPlayback();
        }
    }

    public void stopBackgroundTimeGuard() {
        backgroundTimeHandler.removeCallbacks(backgroundTimeCheck);
        if (backgroundTimeTracking) {
            backgroundTimeTracking = false;
            ScreenTimeTracker.stop(this);
        }
    }

    public boolean hasQueue() { return !uris.isEmpty(); }
    public int getPosition() { return index; }
    public MediaPlayer getPlayer() { return player; }
    public boolean isPrepared() { return prepared; }

    public void playQueue(ArrayList<String> newUris, ArrayList<String> newNames, int start) {
        uris.clear(); names.clear();
        if (newUris != null) uris.addAll(newUris);
        if (newNames != null) names.addAll(newNames);
        if (uris.isEmpty()) { stopPlayback(); return; }
        index = ((start % uris.size()) + uris.size()) % uris.size();
        playAt(index);
    }

    public void playAt(int requested) {
        if (uris.isEmpty()) return;
        index = ((requested % uris.size()) + uris.size()) % uris.size();
        consecutiveFailures = 0;
        openWithFallback(0);
    }

    private void openWithFallback(int attempted) {
        releasePlayer();
        if (attempted >= uris.size()) {
            if (listener != null) listener.onPlaybackError();
            stopForegroundCompat();
            stopSelf();
            return;
        }
        final int failedBefore = attempted;
        try {
            player = new MediaPlayer();
            player.setAudioStreamType(AudioManager.STREAM_MUSIC);
            if (audioManager != null) audioManager.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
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
            index = (index + 1) % uris.size();
            consecutiveFailures = failedBefore + 1;
            openWithFallback(failedBefore + 1);
        }
    }

    private String trackName(int at) {
        return at >= 0 && at < names.size() ? names.get(at) : "Музыка";
    }

    public void onPrepared(MediaPlayer mp) {
        if (mp != player) return;
        prepared = true;
        try { mp.start(); } catch (Exception ignored) { }
        if (listener != null) listener.onTrackPrepared(mp);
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
            if (consecutiveFailures >= uris.size()) {
                if (listener != null) listener.onPlaybackError();
                stopPlayback();
            } else {
                index = (index + 1) % uris.size();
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
        try { if (player.isPlaying()) player.pause(); else player.start(); } catch (Exception ignored) { }
    }

    public void stopPlayback() {
        stopBackgroundTimeGuard();
        releasePlayer();
        uris.clear(); names.clear();
        stopForegroundCompat();
        stopSelf();
    }

    private void releasePlayer() {
        prepared = false;
        if (player != null) {
            try { player.setOnPreparedListener(null); player.setOnCompletionListener(null); player.setOnErrorListener(null); player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
    }

    public void onAudioFocusChange(int change) {
        if (player == null || !prepared) return;
        try {
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                resumeOnFocus = player.isPlaying();
                if (resumeOnFocus) player.pause();
            } else if (change == AudioManager.AUDIOFOCUS_GAIN) {
                player.setVolume(1f, 1f);
                if (resumeOnFocus) player.start();
                resumeOnFocus = false;
            } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                player.setVolume(0.2f, 0.2f);
            }
        } catch (Exception ignored) { }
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
        releasePlayer();
        stopForegroundCompat();
        super.onDestroy();
    }
}