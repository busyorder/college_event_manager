package com.busyorder.collegeeventmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "events_db";
    private static final int DB_VERSION = 2;   // 🔥 incremented version

    private static final String TABLE_EVENTS = "events";

    // columns
    private static final String COL_ID = "id";                // Firestore id (String)
    private static final String COL_USER_ID = "user_id";
    private static final String COL_NAME = "name";
    private static final String COL_DESC = "description";
    private static final String COL_LOCATION = "location";
    private static final String COL_DATETIME = "datetime";
    private static final String COL_IMAGE_URL = "image_url";
    private static final String COL_FINISHED = "finished";
    private static final String COL_REPORT_NOTES = "report_notes";
    private static final String COL_REPORT_IMAGE_URL = "report_image_url";
    private static final String COL_CREATED_AT = "created_at";

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // ---------------------------------------------------------------------
    // CREATE TABLE
    // ---------------------------------------------------------------------
    @Override
    public void onCreate(SQLiteDatabase db) {

        String CREATE = "CREATE TABLE " + TABLE_EVENTS + "("
                + COL_ID + " TEXT PRIMARY KEY,"          // 🔥 String id
                + COL_USER_ID + " TEXT,"
                + COL_NAME + " TEXT,"
                + COL_DESC + " TEXT,"
                + COL_LOCATION + " TEXT,"
                + COL_DATETIME + " INTEGER,"
                + COL_IMAGE_URL + " TEXT,"
                + COL_FINISHED + " INTEGER,"
                + COL_REPORT_NOTES + " TEXT,"
                + COL_REPORT_IMAGE_URL + " TEXT,"
                + COL_CREATED_AT + " INTEGER"
                + ")";

        db.execSQL(CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        onCreate(db);
    }

    // ---------------------------------------------------------------------
    // CRUD OPERATIONS
    // ---------------------------------------------------------------------

    /** Insert or replace (used for Firestore sync cache) */
    // backward compatibility
    public long addEvent(Event e) {
        addOrUpdateEvent(e);
        return 1; // dummy id (not used anymore)
    }

    public void addOrUpdateEvent(Event e) {

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put(COL_ID, e.getId());
        cv.put(COL_USER_ID, e.getUserId());
        cv.put(COL_NAME, e.getName());
        cv.put(COL_DESC, e.getDescription());
        cv.put(COL_LOCATION, e.getLocation());
        cv.put(COL_DATETIME, e.getDateTimeMillis());
        cv.put(COL_IMAGE_URL, e.getImageUrl());
        cv.put(COL_FINISHED, e.isFinished() ? 1 : 0);
        cv.put(COL_REPORT_NOTES, e.getReportNotes());
        cv.put(COL_REPORT_IMAGE_URL, e.getReportImageUrl());
        cv.put(COL_CREATED_AT, e.getCreatedAt());

        db.insertWithOnConflict(TABLE_EVENTS, null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);

        db.close();
    }

    /** Delete one event */
    public int deleteEvent(String id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_EVENTS,
                COL_ID + "=?", new String[]{id});
        db.close();
        return rows;
    }

    /** Get one event */
    public Event getEvent(String id) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor c = db.query(TABLE_EVENTS, null,
                COL_ID + "=?", new String[]{id},
                null, null, null);

        if (c != null && c.moveToFirst()) {
            Event e = cursorToEvent(c);
            c.close();
            db.close();
            return e;
        }

        if (c != null) c.close();
        db.close();
        return null;
    }

    /** Get all events */
    public ArrayList<Event> getAllEvents() {

        ArrayList<Event> list = new ArrayList<>();

        String select = "SELECT * FROM " + TABLE_EVENTS +
                " ORDER BY " + COL_DATETIME + " ASC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(select, null);

        if (c.moveToFirst()) {
            do {
                list.add(cursorToEvent(c));
            } while (c.moveToNext());
        }

        c.close();
        db.close();
        return list;
    }

    // ---------------------------------------------------------------------
    // 🔍 SEARCH EVENTS
    // ---------------------------------------------------------------------
    public ArrayList<Event> searchEvents(String keyword) {

        ArrayList<Event> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query =
                "SELECT * FROM " + TABLE_EVENTS +
                        " WHERE " + COL_NAME + " LIKE ? " +
                        " ORDER BY " + COL_DATETIME + " ASC";

        String key = "%" + keyword + "%";

        Cursor c = db.rawQuery(query, new String[]{key});

        if (c.moveToFirst()) {
            do {
                list.add(cursorToEvent(c));
            } while (c.moveToNext());
        }

        c.close();
        db.close();
        return list;
    }

    // ---------------------------------------------------------------------
    // 📅 SEARCH EVENTS BY DATE RANGE
    // ---------------------------------------------------------------------
    public ArrayList<Event> searchEventsByDate(long startMillis, long endMillis) {

        ArrayList<Event> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query =
                "SELECT * FROM " + TABLE_EVENTS +
                        " WHERE " + COL_DATETIME + " BETWEEN ? AND ? " +
                        " ORDER BY " + COL_DATETIME + " ASC";

        Cursor c = db.rawQuery(query,
                new String[]{
                        String.valueOf(startMillis),
                        String.valueOf(endMillis)
                });

        if (c.moveToFirst()) {
            do {
                list.add(cursorToEvent(c));
            } while (c.moveToNext());
        }

        c.close();
        db.close();
        return list;
    }

    /** Clear all cached events */
    public void clearAllEvents() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_EVENTS, null, null);
        db.close();
    }

    // ---------------------------------------------------------------------
    // CURSOR → EVENT OBJECT
    // ---------------------------------------------------------------------
    private Event cursorToEvent(Cursor c) {

        Event e = new Event();

        e.setId(c.getString(c.getColumnIndexOrThrow(COL_ID)));
        e.setUserId(c.getString(c.getColumnIndexOrThrow(COL_USER_ID)));
        e.setName(c.getString(c.getColumnIndexOrThrow(COL_NAME)));
        e.setDescription(c.getString(c.getColumnIndexOrThrow(COL_DESC)));
        e.setLocation(c.getString(c.getColumnIndexOrThrow(COL_LOCATION)));
        e.setDateTimeMillis(c.getLong(c.getColumnIndexOrThrow(COL_DATETIME)));
        e.setImageUrl(c.getString(c.getColumnIndexOrThrow(COL_IMAGE_URL)));
        e.setFinished(c.getInt(c.getColumnIndexOrThrow(COL_FINISHED)) == 1);
        e.setReportNotes(c.getString(c.getColumnIndexOrThrow(COL_REPORT_NOTES)));
        e.setReportImageUrl(c.getString(c.getColumnIndexOrThrow(COL_REPORT_IMAGE_URL)));
        e.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(COL_CREATED_AT)));

        return e;
    }
}
