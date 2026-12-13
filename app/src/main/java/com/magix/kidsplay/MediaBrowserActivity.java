package com.magix.kidsplay;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;

public class MediaBrowserActivity extends Activity {
    private static final int PICK_TREE = 410;
    private String category;
    private String preferenceKey;
    private String folder;
    private boolean parentMode;
    private ArrayList<MediaLibrary.Item> items = new ArrayList<MediaLibrary.Item>();
    private LibraryDatabase database;
    private LinearLayout root;
    private TextView status;
    private ListView list;
    private ScreenTimeGuard timeGuard;
    private LibraryScanTask scanTask;
    private boolean permissionRecoveryInProgress;

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    public void onCreate(Bundle state) {
        super.onCreate(state);
        timeGuard = new ScreenTimeGuard(this);
        parentMode = getIntent().getBooleanExtra("parent_mode", false);
        category = getIntent().getStringExtra("category");
        if (category == null) category = "video";
        preferenceKey = "folder_" + category;
        database = new LibraryDatabase(this);
        folder = getPreferences(MODE_PRIVATE).getString(preferenceKey, "");
        buildScreen();
        if (folder.length() > 0) {
            if (ensureFolderPermission()) loadLibrary(false);
        } else if (parentMode) chooseFolder();
        else { android.widget.Toast.makeText(this, R.string.folder_not_configured, android.widget.Toast.LENGTH_LONG).show(); finish(); }
    }

    protected void onResume() {
        super.onResume();
        if (!parentMode && timeGuard != null) timeGuard.onResume();
        if (folder != null && folder.length() > 0) ensureFolderPermission();
    }

    private boolean ensureFolderPermission() {
        if (MediaLibrary.hasPersistedTreePermission(this, folder)) {
            permissionRecoveryInProgress = false;
            return true;
        }
        if (parentMode) {
            if (!permissionRecoveryInProgress) {
                permissionRecoveryInProgress = true;
                android.widget.Toast.makeText(this, R.string.folder_access_lost, android.widget.Toast.LENGTH_LONG).show();
                chooseFolder();
            }
        } else {
            android.widget.Toast.makeText(this, R.string.folder_access_lost, android.widget.Toast.LENGTH_LONG).show();
            finish();
        }
        return false;
    }
    protected void onPause() { if (!parentMode && timeGuard != null) timeGuard.onPause(); super.onPause(); }

    protected void onDestroy() {
        if (scanTask != null) scanTask.cancel(true);
        super.onDestroy();
    }

    private void buildScreen() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));
        ThemeManager.Palette palette = ThemeManager.palette(this);
        root.setBackgroundColor(palette.background);
        TextView title = new TextView(this);
        title.setText("video".equals(category) ? R.string.video : ("music".equals(category) ? R.string.music : R.string.photos));
        title.setTextColor(palette.text); title.setTextSize(26); title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(58)));
        if (parentMode) {
            LinearLayout actions = new LinearLayout(this);
            Button folderButton = new Button(this); folderButton.setText(R.string.choose_folder);
            folderButton.setTextSize(18); folderButton.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { chooseFolder(); }
            });
            Button refresh = new Button(this); refresh.setText(R.string.refresh_library);
            refresh.setTextSize(18); refresh.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { loadLibrary(true); }
            });
            actions.addView(folderButton, new LinearLayout.LayoutParams(0, dp(58), 1));
            actions.addView(refresh, new LinearLayout.LayoutParams(0, dp(58), 1));
            root.addView(actions);
        }
        status = new TextView(this); status.setTextColor(0xffffffff); status.setTextSize(16);
        root.addView(status, new LinearLayout.LayoutParams(-1, dp(42)));
        list = new ListView(this);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        Button back = new Button(this); back.setText(R.string.back); back.setTextSize(20);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        root.addView(back, new LinearLayout.LayoutParams(-1, dp(58)));
        setContentView(root);
        list.setOnItemClickListener((parent, view, position, id) -> openItem(position));
    }

    private void chooseFolder() {
        if (Build.VERSION.SDK_INT >= 21) {
            try {
                Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT_TREE");
                startActivityForResult(intent, PICK_TREE);
                return;
            } catch (Exception ignored) { }
        }
        final EditText path = new EditText(this);
        path.setSingleLine(true);
        path.setText(folder.length() == 0 ? new File("/sdcard").getAbsolutePath() : folder);
        new AlertDialog.Builder(this).setTitle(R.string.folder_path)
            .setView(path).setPositiveButton(R.string.save, (dialog, which) -> {
                folder = path.getText().toString().trim();
                getPreferences(MODE_PRIVATE).edit().putString(preferenceKey, folder).commit();
                loadLibrary(true);
            }).setNegativeButton(R.string.cancel, null).show();
    }

    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_TREE) {
            if (resultCode != RESULT_OK || data == null) {
                if (permissionRecoveryInProgress) finish();
                return;
            }
            Uri uri = data.getData();
            if (uri == null) return;
            int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
            if (flags == 0) {
                android.widget.Toast.makeText(this, R.string.folder_access_lost, android.widget.Toast.LENGTH_LONG).show();
                if (permissionRecoveryInProgress) finish();
                return;
            }
            try { getContentResolver().takePersistableUriPermission(uri, flags); }
            catch (Exception ignored) {
                android.widget.Toast.makeText(this, R.string.folder_access_lost, android.widget.Toast.LENGTH_LONG).show();
                if (permissionRecoveryInProgress) finish();
                return;
            }
            if (!MediaLibrary.hasPersistedTreePermission(this, uri.toString())) {
                android.widget.Toast.makeText(this, R.string.folder_access_lost, android.widget.Toast.LENGTH_LONG).show();
                if (permissionRecoveryInProgress) finish();
                return;
            }
            folder = uri.toString();
            permissionRecoveryInProgress = false;
            getPreferences(MODE_PRIVATE).edit().putString(preferenceKey, folder).commit();
            loadLibrary(true);
        }
    }

    private void loadLibrary(boolean rescan) {
        if (folder.length() == 0) { chooseFolder(); return; }
        if (!rescan) {
            items = database.get(category, folder);
            if (items.size() > 0) {
                showItems();
                return;
            }
        }
        startScan();
    }

    private void startScan() {
        if (scanTask != null) scanTask.cancel(true);
        status.setText(R.string.scanning);
        scanTask = new LibraryScanTask();
        scanTask.execute();
    }

    private void showItems() {
        status.setText(getString(R.string.files_found, items.size()));
        ArrayList<String> names = new ArrayList<String>();
        for (MediaLibrary.Item item : items) names.add(item.name);
        list.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, names));
    }

    private class LibraryScanTask extends AsyncTask<Void, Integer, MediaLibrary.ScanResult> {
        protected MediaLibrary.ScanResult doInBackground(Void... ignored) {
            MediaLibrary.ScanResult scanned = MediaLibrary.scanChecked(getApplicationContext(), category, folder,
                new MediaLibrary.ScanListener() {
                    public boolean isCancelled() { return LibraryScanTask.this.isCancelled(); }
                    public void onProgress(int visited, int found) {
                        if (!isCancelled()) publishProgress(visited, found);
                    }
                });
            if (!isCancelled() && scanned.complete && !scanned.cancelled) {
                database.replace(category, folder, scanned.items);
            }
            return scanned;
        }

        protected void onProgressUpdate(Integer... values) {
            if (scanTask == this && !isFinishing()) {
                status.setText(getString(R.string.scanning_progress, values[0], values[1]));
            }
        }

        protected void onPostExecute(MediaLibrary.ScanResult result) {
            if (scanTask != this || isFinishing()) return;
            scanTask = null;
            if (result.complete && !result.cancelled) {
                items = result.items;
                showItems();
            } else {
                items = database.get(category, folder);
                showItems();
                status.setText(R.string.scan_incomplete);
            }
        }

        protected void onCancelled(MediaLibrary.ScanResult result) {
            if (scanTask == this) {
                scanTask = null;
                if (!isFinishing()) status.setText(getString(R.string.files_found, items.size()));
            }
        }
    }

    private void openItem(int position) {
        if (position < 0 || position >= items.size()) return;
        Intent intent = new Intent(this, MediaPlaybackActivity.class);
        intent.putExtra("category", category);
        intent.putExtra("position", position);
        ArrayList<String> uris = new ArrayList<String>();
        ArrayList<String> names = new ArrayList<String>();
        for (MediaLibrary.Item item : items) { uris.add(item.uri); names.add(item.name); }
        intent.putStringArrayListExtra("uris", uris);
        intent.putStringArrayListExtra("names", names);
        startActivity(intent);
    }
}
