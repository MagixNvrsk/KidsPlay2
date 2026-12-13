package com.magix.kidsplay;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.RadioGroup;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

public class ParentSetupActivity extends Activity {
    private static final String PREFS = "kidsplay_parent";
    private static final String SALT = "pin_salt";
    private static final String HASH = "pin_hash";
    private CheckBox autostartCheckBox;
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    public void onCreate(Bundle state) {
        super.onCreate(state);
        if (getSharedPreferences(PREFS, MODE_PRIVATE).contains(HASH)) showPinEntry();
        else showPinCreation();
    }

    private EditText pinField(String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        field.setTextSize(22);
        return field;
    }

    private void showPinCreation() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(24), dp(24), dp(24));
        TextView title = new TextView(this); title.setText(R.string.pin_setup_message); title.setTextSize(20);
        box.addView(title);
        final EditText first = pinField("4 цифры"); box.addView(first);
        final EditText second = pinField(getString(R.string.pin_confirm)); box.addView(second);
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.pin_setup_title)
            .setView(box).setCancelable(false).setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, (ignored, which) -> finish()).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v -> {
                String a = first.getText().toString();
                String b = second.getText().toString();
                if (!PinInputValidator.isValidPair(a, b)) {
                    Toast.makeText(this, R.string.pin_mismatch, Toast.LENGTH_LONG).show();
                    return;
                }
                byte[] salt = PinSecurity.newSalt();
                boolean saved = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(SALT, hex(salt)).putString(HASH, PinSecurity.hashPin(a, salt))
                    .putString("pin_hash_algorithm", PinSecurity.ALGORITHM).commit();
                if (saved) {
                    dialog.dismiss();
                    showSettings();
                } else {
                    Toast.makeText(this, R.string.pin_save_failed, Toast.LENGTH_LONG).show();
                }
            }));
        dialog.show();
    }

    private void showPinEntry() {
        final android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        long wallNow = System.currentTimeMillis();
        long elapsedNow = SystemClock.elapsedRealtime();
        long lockUntil = prefs.getLong("pin_lock_until", 0L);
        long lockStartedElapsed = prefs.getLong("pin_lock_started_elapsed", 0L);
        long lockUntilElapsed = prefs.getLong("pin_lock_until_elapsed", 0L);
        if (PinLockout.isLocked(lockUntil, lockStartedElapsed, lockUntilElapsed, wallNow, elapsedNow)) {
            Toast.makeText(this, R.string.pin_locked, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        // Remove expired or legacy lockout metadata before accepting another attempt.
        prefs.edit().remove("pin_lock_until").remove("pin_lock_started_elapsed")
            .remove("pin_lock_until_elapsed").apply();
        final EditText pin = pinField("PIN");
        new AlertDialog.Builder(this).setTitle(R.string.parent_mode).setView(pin)
            .setCancelable(false).setPositiveButton(R.string.save, (dialog, which) -> {
                String value = pin.getText().toString();
                String storedHash = prefs.getString(HASH, "");
                byte[] storedSalt = unhex(prefs.getString(SALT, ""));
                String algorithm = prefs.getString("pin_hash_algorithm", "sha256");
                boolean knownAlgorithm = PinSecurity.ALGORITHM.equals(algorithm) || "sha256".equals(algorithm);
                boolean valid = value.length() == 4 && knownAlgorithm
                    && PinSecurity.verify(value, storedSalt, storedHash,
                        PinSecurity.ALGORITHM.equals(algorithm));
                if (valid) {
                    android.content.SharedPreferences.Editor success = prefs.edit()
                        .putInt("pin_failures", 0).remove("pin_lock_until")
                        .remove("pin_lock_started_elapsed").remove("pin_lock_until_elapsed");
                    if (!PinSecurity.ALGORITHM.equals(algorithm)) {
                        byte[] upgradedSalt = PinSecurity.newSalt();
                        success.putString(SALT, hex(upgradedSalt))
                            .putString(HASH, PinSecurity.hashPin(value, upgradedSalt))
                            .putString("pin_hash_algorithm", PinSecurity.ALGORITHM);
                    }
                    success.commit();
                    showSettings();
                } else {
                    int failures = PinLockout.nextFailureCount(prefs.getInt("pin_failures", 0));
                    android.content.SharedPreferences.Editor edit = prefs.edit().putInt("pin_failures", failures);
                    if (failures >= 5) {
                        long failedAtWall = System.currentTimeMillis();
                        long failedAtElapsed = SystemClock.elapsedRealtime();
                        edit.putInt("pin_failures", 0)
                            .putLong("pin_lock_until", failedAtWall + PinLockout.LOCKOUT_MILLIS)
                            .putLong("pin_lock_started_elapsed", failedAtElapsed)
                            .putLong("pin_lock_until_elapsed", failedAtElapsed + PinLockout.LOCKOUT_MILLIS);
                    }
                    edit.commit();
                    Toast.makeText(this, failures >= 5 ? R.string.pin_locked : R.string.pin_mismatch, Toast.LENGTH_LONG).show();
                    finish();
                }
            }).setNegativeButton(R.string.cancel, (dialog, which) -> finish()).show();
    }

    private void showSettings() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(18), dp(18), dp(18), dp(18));
        root.setBackgroundColor(ThemeManager.palette(this).background);
        TextView title = new TextView(this); title.setText(R.string.parent_mode); title.setTextColor(0xffffffff); title.setTextSize(26);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(58)));
        TextView themeLabel = new TextView(this); themeLabel.setText(R.string.theme_title); themeLabel.setTextColor(0xffffffff); themeLabel.setTextSize(18); root.addView(themeLabel);
        final RadioGroup themes = new RadioGroup(this); themes.setOrientation(RadioGroup.VERTICAL);
        RadioButton spaceTheme = new RadioButton(this); spaceTheme.setId(1); spaceTheme.setText(R.string.theme_space); spaceTheme.setTextColor(0xffffffff); themes.addView(spaceTheme);
        RadioButton magicTheme = new RadioButton(this); magicTheme.setId(2); magicTheme.setText(R.string.theme_magic); magicTheme.setTextColor(0xffffffff); themes.addView(magicTheme);
        themes.check(ThemeManager.isMagic(this) ? 2 : 1); root.addView(themes);
        addFolderButton(root, R.string.video, "video");
        addFolderButton(root, R.string.music, "music");
        addFolderButton(root, R.string.photos, "photos");
        final CheckBox immersive = new CheckBox(this); immersive.setText(R.string.fullscreen);
        immersive.setTextColor(0xffffffff);
        immersive.setChecked(getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("immersive", true));
        immersive.setOnCheckedChangeListener((button, checked) -> getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("immersive", checked).commit());
        root.addView(immersive);
        final CheckBox autostart = new CheckBox(this);
        autostartCheckBox = autostart;
        autostart.setText(R.string.autostart);
        autostart.setTextColor(0xffffffff);
        autostart.setChecked(getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("autostart", false));
        autostart.setOnCheckedChangeListener((button, checked) -> {
            if (checked) requestNotificationPermissionIfNeeded();
        });
        root.addView(autostart);
        if (autostart.isChecked()) requestNotificationPermissionIfNeeded();
        TextView limitLabel = new TextView(this); limitLabel.setTextColor(0xffffffff); limitLabel.setText(R.string.daily_limit);
        root.addView(limitLabel);
        final SeekBar limit = new SeekBar(this); limit.setMax(24);
        limit.setProgress(getSharedPreferences(PREFS, MODE_PRIVATE).getInt("daily_limit", 0) / 15);
        root.addView(limit);
        TextView bonusLabel = new TextView(this); bonusLabel.setTextColor(0xffffffff);
        bonusLabel.setText(getString(R.string.bonus_time, getSharedPreferences(PREFS, MODE_PRIVATE).getInt("bonus_minutes_today", 0)));
        root.addView(bonusLabel);
        final SeekBar bonus = new SeekBar(this); bonus.setMax(72); bonus.setProgress(0);
        root.addView(bonus);
        TextView slideshowLabel = new TextView(this);
        slideshowLabel.setTextColor(0xffffffff);
        slideshowLabel.setText(R.string.slideshow_interval);
        root.addView(slideshowLabel);
        final RadioGroup slideshowIntervals = new RadioGroup(this);
        slideshowIntervals.setOrientation(RadioGroup.HORIZONTAL);
        int savedInterval = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("slideshow_interval_seconds", 5);
        int[] intervalValues = new int[] {3, 5, 10, 15};
        for (int seconds : intervalValues) {
            RadioButton option = new RadioButton(this);
            option.setId(seconds);
            option.setText(getString(R.string.seconds_value, seconds));
            option.setTextColor(0xffffffff);
            slideshowIntervals.addView(option);
        }
        if (savedInterval != 3 && savedInterval != 5 && savedInterval != 10 && savedInterval != 15) savedInterval = 5;
        slideshowIntervals.check(savedInterval);
        root.addView(slideshowIntervals);
        bonus.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                bonusLabel.setText(getString(R.string.bonus_time, progress * 5));
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        Button resetToday = new Button(this); resetToday.setText(R.string.reset_today);
        resetToday.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setMessage(R.string.reset_today_confirm)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, (dialog, which) -> {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putLong("spent_today_ms", 0L).putInt("bonus_minutes_today", 0)
                    .putString("screen_day", new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date()))
                    .commit();
                Toast.makeText(this, R.string.limit_reset, Toast.LENGTH_SHORT).show();
                showSettings();
            }).show());
        root.addView(resetToday, new LinearLayout.LayoutParams(-1, dp(54)));
        Button changePin = new Button(this); changePin.setText(R.string.change_pin);
        changePin.setOnClickListener(v -> changePin());
        root.addView(changePin, new LinearLayout.LayoutParams(-1, dp(54)));
        Button save = new Button(this); save.setText(R.string.save);
        save.setOnClickListener(v -> {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("daily_limit", limit.getProgress() * 15).putBoolean("autostart", autostart.isChecked()).putString("theme", themes.getCheckedRadioButtonId() == 2 ? ThemeManager.MAGIC : ThemeManager.SPACE).putInt("bonus_minutes_today", Math.min(360, getSharedPreferences(PREFS, MODE_PRIVATE).getInt("bonus_minutes_today", 0) + bonus.getProgress() * 5)).putInt("slideshow_interval_seconds", slideshowIntervals.getCheckedRadioButtonId()).commit();
            Toast.makeText(this, R.string.pin_saved, Toast.LENGTH_SHORT).show();
            finish();
        });
        root.addView(save, new LinearLayout.LayoutParams(-1, dp(58)));
        setContentView(root);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 77);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 77 && (grantResults.length == 0
                || grantResults[0] != android.content.pm.PackageManager.PERMISSION_GRANTED)) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("autostart", false).commit();
            if (autostartCheckBox != null) autostartCheckBox.setChecked(false);
            Toast.makeText(this, R.string.notification_permission_required, Toast.LENGTH_LONG).show();
        }
    }

    private void addFolderButton(LinearLayout root, int label, final String category) {
        Button b = new Button(this); b.setText(getString(R.string.choose_folder) + ": " + getString(label)); b.setTextSize(18);
        b.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(this, MediaBrowserActivity.class);
            intent.putExtra("category", category);
            intent.putExtra("parent_mode", true);
            startActivity(intent);
        });
        root.addView(b, new LinearLayout.LayoutParams(-1, dp(60)));
    }

    private static String hex(byte[] data) {
        StringBuilder out = new StringBuilder();
        for (byte b : data) out.append(String.format("%02x", b & 255));
        return out.toString();
    }
    private static byte[] unhex(String value) {
        if (value == null || value.length() % 2 != 0) return new byte[0];
        byte[] out = new byte[value.length()/2];
        try { for (int i=0;i<out.length;i++) out[i]=(byte)Integer.parseInt(value.substring(i*2,i*2+2),16); }
        catch (Exception e) { return new byte[0]; }
        return out;
    }
    private void changePin() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(4));
        final EditText first = pinField(getString(R.string.new_pin));
        final EditText second = pinField(getString(R.string.pin_confirm));
        box.addView(first);
        box.addView(second);
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.change_pin)
            .setView(box).setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v -> {
                String a = first.getText().toString();
                String b = second.getText().toString();
                if (!PinInputValidator.isValidPair(a, b)) {
                    Toast.makeText(this, R.string.pin_mismatch, Toast.LENGTH_LONG).show();
                    return;
                }
                byte[] salt = PinSecurity.newSalt();
                boolean saved = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(SALT, hex(salt)).putString(HASH, PinSecurity.hashPin(a, salt))
                    .putString("pin_hash_algorithm", PinSecurity.ALGORITHM)
                    .putInt("pin_failures", 0).remove("pin_lock_until")
                    .remove("pin_lock_started_elapsed").remove("pin_lock_until_elapsed")
                    .commit();
                if (saved) {
                    Toast.makeText(this, R.string.pin_changed, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, R.string.pin_save_failed, Toast.LENGTH_LONG).show();
                }
            }));
        dialog.show();
    }
}
