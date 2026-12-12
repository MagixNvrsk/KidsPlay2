package com.magix.kidsplay;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;

public class LibraryDatabase extends SQLiteOpenHelper {
    public LibraryDatabase(Context context) { super(context, "kidsplay-library.db", null, 2); }

    public void onCreate(SQLiteDatabase db) {
        createMediaTable(db);
        createSourceTable(db);
    }

    private void createMediaTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE media (_id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL)");
        db.execSQL("CREATE INDEX media_category ON media(category)");
    }

    private void createSourceTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE library_sources (category TEXT PRIMARY KEY NOT NULL, source TEXT NOT NULL)");
    }

    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) createSourceTable(db);
    }

    public synchronized void replace(String category, String source, ArrayList<MediaLibrary.Item> items) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("media", "category=?", new String[] { category });
            for (MediaLibrary.Item item : items) {
                ContentValues values = new ContentValues();
                values.put("category", category);
                values.put("name", item.name);
                values.put("uri", item.uri);
                db.insert("media", null, values);
            }
            ContentValues sourceValues = new ContentValues();
            sourceValues.put("category", category);
            sourceValues.put("source", source);
            db.insertWithOnConflict("library_sources", null, sourceValues, SQLiteDatabase.CONFLICT_REPLACE);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public synchronized ArrayList<MediaLibrary.Item> get(String category, String source) {
        ArrayList<MediaLibrary.Item> items = new ArrayList<MediaLibrary.Item>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor sourceCursor = db.query("library_sources", new String[] {"source"},
                "category=?", new String[] {category}, null, null, null);
        try {
            if (!sourceCursor.moveToFirst() || !source.equals(sourceCursor.getString(0))) return items;
        } finally { sourceCursor.close(); }
        Cursor c = db.query("media", new String[] {"name", "uri"},
                "category=?", new String[] {category}, null, null, "name COLLATE NOCASE ASC");
        try {
            while (c.moveToNext()) items.add(new MediaLibrary.Item(c.getString(0), c.getString(1)));
        } finally { c.close(); }
        return items;
    }
}
