package com.example.vibehub.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.vibehub.model.QueueRequestModel;
import com.example.vibehub.model.SongModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Helper SQLite Lokal VibeHub (Mode Pengunjung).
 * Mengelola katalog lagu kafe dan antrean request lagu beserta sistem voting & riwayat.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "vibehub_jukebox.db";
    private static final int DATABASE_VERSION = 1;

    // Tabel Katalog Lagu
    private static final String TABLE_SONGS = "tbl_songs";
    private static final String COL_S_ID = "id";
    private static final String COL_S_TITLE = "title";
    private static final String COL_S_ARTIST = "artist";
    private static final String COL_S_GENRE = "genre";
    private static final String COL_S_DURATION = "duration_seconds";
    private static final String COL_S_COLOR = "accent_color";

    // Tabel Antrean Request
    private static final String TABLE_QUEUE = "tbl_queue";
    private static final String COL_Q_ID = "id";
    private static final String COL_Q_SONG_ID = "song_id";
    private static final String COL_Q_TITLE = "song_title";
    private static final String COL_Q_ARTIST = "artist";
    private static final String COL_Q_GENRE = "genre";
    private static final String COL_Q_DURATION = "duration_seconds";
    private static final String COL_Q_REQUESTER = "requester_name";
    private static final String COL_Q_TABLE = "table_number";
    private static final String COL_Q_NOTES = "notes";
    private static final String COL_Q_VOTES = "votes";
    private static final String COL_Q_UPVOTED = "is_upvoted";
    private static final String COL_Q_MINE = "is_mine";
    private static final String COL_Q_STATUS = "status";
    private static final String COL_Q_CREATED = "created_at";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createSongs = "CREATE TABLE " + TABLE_SONGS + " ("
                + COL_S_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_S_TITLE + " TEXT NOT NULL, "
                + COL_S_ARTIST + " TEXT NOT NULL, "
                + COL_S_GENRE + " TEXT NOT NULL, "
                + COL_S_DURATION + " INTEGER NOT NULL, "
                + COL_S_COLOR + " TEXT)";
        db.execSQL(createSongs);

        String createQueue = "CREATE TABLE " + TABLE_QUEUE + " ("
                + COL_Q_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_Q_SONG_ID + " INTEGER, "
                + COL_Q_TITLE + " TEXT NOT NULL, "
                + COL_Q_ARTIST + " TEXT NOT NULL, "
                + COL_Q_GENRE + " TEXT, "
                + COL_Q_DURATION + " INTEGER NOT NULL, "
                + COL_Q_REQUESTER + " TEXT NOT NULL, "
                + COL_Q_TABLE + " TEXT NOT NULL, "
                + COL_Q_NOTES + " TEXT, "
                + COL_Q_VOTES + " INTEGER DEFAULT 1, "
                + COL_Q_UPVOTED + " INTEGER DEFAULT 0, "
                + COL_Q_MINE + " INTEGER DEFAULT 0, "
                + COL_Q_STATUS + " TEXT NOT NULL, "
                + COL_Q_CREATED + " TEXT)";
        db.execSQL(createQueue);

        seedDefaultSongs(db);
        seedInitialDemoQueue(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_QUEUE);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SONGS);
        onCreate(db);
    }

    private void seedDefaultSongs(SQLiteDatabase db) {
        Object[][] songs = new Object[][]{
                {"Hati-Hati di Jalan", "Tulus", "Indo Pop", 242, "#1DB954"},
                {"Evaluasi", "Hindia", "Indie", 191, "#06B6D4"},
                {"Satu Bulan", "Bernadya", "Indo Pop", 200, "#8B5CF6"},
                {"Penjaga Hati", "Nadhif Basalamah", "Indo Pop", 260, "#2563EB"},
                {"Monokrom", "Tulus", "Indo Pop", 214, "#10B981"},
                {"Dan...", "Sheila On 7", "Akustik", 286, "#F59E0B"},
                {"Kenangan Manis", "Pamungkas", "Indie", 207, "#EF4444"},
                {"Sial", "Mahalini", "Indo Pop", 243, "#EC4899"},
                {"Secukupnya", "Hindia", "Indie", 205, "#14B8A6"},
                {"Gala Bunga Matahari", "Sal Priadi", "Indie", 210, "#F97316"},
                {"Alexandra", "Reality Club", "Indie", 232, "#6366F1"},
                {"Zona Nyaman", "Fourtwnty", "Akustik", 254, "#22C55E"},
                {"Best Part", "Daniel Caesar ft. H.E.R.", "Chill / R&B", 209, "#8B5CF6"},
                {"Slow Dancing in the Dark", "Joji", "Chill / R&B", 209, "#06B6D4"},
                {"Yellow", "Coldplay", "Akustik", 267, "#EAB308"}
        };

        for (Object[] s : songs) {
            ContentValues cv = new ContentValues();
            cv.put(COL_S_TITLE, (String) s[0]);
            cv.put(COL_S_ARTIST, (String) s[1]);
            cv.put(COL_S_GENRE, (String) s[2]);
            cv.put(COL_S_DURATION, (Integer) s[3]);
            cv.put(COL_S_COLOR, (String) s[4]);
            db.insert(TABLE_SONGS, null, cv);
        }
    }

    private void seedInitialDemoQueue(SQLiteDatabase db) {
        String now = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());

        insertQueueRow(db, 1, "Hati-Hati di Jalan", "Tulus", "Indo Pop", 242,
                "Rina", "Meja 02", "Lagu wajib sore di kafe!", 9, 0, 0, QueueRequestModel.STATUS_PLAYING, now);

        insertQueueRow(db, 2, "Evaluasi", "Hindia", "Indie", 191,
                "Dimas", "Meja 05", "Semangat buat yang lagi nugas!", 7, 0, 0, QueueRequestModel.STATUS_QUEUED, now);

        insertQueueRow(db, 13, "Best Part", "Daniel Caesar ft. H.E.R.", "Chill / R&B", 209,
                "Hasbi", "Meja 04", "Biar suasana kafe makin chill", 5, 1, 1, QueueRequestModel.STATUS_QUEUED, now);

        insertQueueRow(db, 6, "Dan...", "Sheila On 7", "Akustik", 286,
                "Alya & Tim", "Meja 01", "Nostalgia bareng anak kampus", 3, 0, 0, QueueRequestModel.STATUS_QUEUED, now);

        insertQueueRow(db, 10, "Gala Bunga Matahari", "Sal Priadi", "Indie", 210,
                "Bima", "Meja 07", "Request buat meja sebelah", 2, 0, 0, QueueRequestModel.STATUS_QUEUED, now);
    }

    private void insertQueueRow(SQLiteDatabase db, int songId, String title, String artist, String genre,
                                int duration, String requester, String table, String notes,
                                int votes, int upvoted, int isMine, String status, String createdAt) {
        ContentValues cv = new ContentValues();
        cv.put(COL_Q_SONG_ID, songId);
        cv.put(COL_Q_TITLE, title);
        cv.put(COL_Q_ARTIST, artist);
        cv.put(COL_Q_GENRE, genre);
        cv.put(COL_Q_DURATION, duration);
        cv.put(COL_Q_REQUESTER, requester);
        cv.put(COL_Q_TABLE, table);
        cv.put(COL_Q_NOTES, notes);
        cv.put(COL_Q_VOTES, votes);
        cv.put(COL_Q_UPVOTED, upvoted);
        cv.put(COL_Q_MINE, isMine);
        cv.put(COL_Q_STATUS, status);
        cv.put(COL_Q_CREATED, createdAt);
        db.insert(TABLE_QUEUE, null, cv);
    }

    public ArrayList<SongModel> getAllSongs() {
        ArrayList<SongModel> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_SONGS + " ORDER BY " + COL_S_ID + " ASC", null);
        if (cursor.moveToFirst()) {
            do {
                SongModel s = new SongModel(
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_S_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_S_TITLE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_S_ARTIST)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_S_GENRE)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_S_DURATION)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_S_COLOR))
                );
                list.add(s);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public long insertRequest(QueueRequestModel item) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.insert(TABLE_QUEUE, null, toQueueContentValues(item));
    }

    public int updateRequest(QueueRequestModel item) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.update(TABLE_QUEUE, toQueueContentValues(item), COL_Q_ID + " = ?", new String[]{String.valueOf(item.getId())});
    }

    public int deleteRequest(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_QUEUE, COL_Q_ID + " = ?", new String[]{String.valueOf(id)});
    }

    private ContentValues toQueueContentValues(QueueRequestModel item) {
        ContentValues cv = new ContentValues();
        cv.put(COL_Q_SONG_ID, item.getSongId());
        cv.put(COL_Q_TITLE, item.getSongTitle());
        cv.put(COL_Q_ARTIST, item.getArtist());
        cv.put(COL_Q_GENRE, item.getGenre());
        cv.put(COL_Q_DURATION, item.getDurationSeconds());
        cv.put(COL_Q_REQUESTER, item.getRequesterName());
        cv.put(COL_Q_TABLE, item.getTableNumber());
        cv.put(COL_Q_NOTES, item.getNotes());
        cv.put(COL_Q_VOTES, item.getVotes());
        cv.put(COL_Q_UPVOTED, item.isUpvotedByMe() ? 1 : 0);
        cv.put(COL_Q_MINE, item.isMyRequest() ? 1 : 0);
        cv.put(COL_Q_STATUS, item.getStatus());
        cv.put(COL_Q_CREATED, item.getCreatedAt());
        return cv;
    }

    public QueueRequestModel getNowPlayingRequest() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_QUEUE + " WHERE " + COL_Q_STATUS + " = ? LIMIT 1",
                new String[]{QueueRequestModel.STATUS_PLAYING}
        );
        QueueRequestModel result = null;
        if (cursor.moveToFirst()) {
            result = cursorToQueueModel(cursor);
        }
        cursor.close();
        return result;
    }

    public ArrayList<QueueRequestModel> getQueuedRequestsOrderedByVote() {
        ArrayList<QueueRequestModel> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_QUEUE + " WHERE " + COL_Q_STATUS + " = ? "
                        + "ORDER BY " + COL_Q_VOTES + " DESC, " + COL_Q_ID + " ASC",
                new String[]{QueueRequestModel.STATUS_QUEUED}
        );
        if (cursor.moveToFirst()) {
            do {
                list.add(cursorToQueueModel(cursor));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public ArrayList<QueueRequestModel> getMyRequests() {
        ArrayList<QueueRequestModel> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_QUEUE + " WHERE " + COL_Q_MINE + " = 1 ORDER BY " + COL_Q_ID + " DESC",
                null
        );
        if (cursor.moveToFirst()) {
            do {
                list.add(cursorToQueueModel(cursor));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public void toggleUpvote(QueueRequestModel item) {
        SQLiteDatabase db = this.getWritableDatabase();
        boolean newUpvoted = !item.isUpvotedByMe();
        int newVotes = newUpvoted ? (item.getVotes() + 1) : Math.max(0, item.getVotes() - 1);

        ContentValues cv = new ContentValues();
        cv.put(COL_Q_UPVOTED, newUpvoted ? 1 : 0);
        cv.put(COL_Q_VOTES, newVotes);
        db.update(TABLE_QUEUE, cv, COL_Q_ID + " = ?", new String[]{String.valueOf(item.getId())});

        item.setUpvotedByMe(newUpvoted);
        item.setVotes(newVotes);
    }

    public QueueRequestModel advanceNextTrack() {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues finishedCv = new ContentValues();
        finishedCv.put(COL_Q_STATUS, QueueRequestModel.STATUS_FINISHED);
        db.update(TABLE_QUEUE, finishedCv, COL_Q_STATUS + " = ?", new String[]{QueueRequestModel.STATUS_PLAYING});

        ArrayList<QueueRequestModel> queued = getQueuedRequestsOrderedByVote();
        if (!queued.isEmpty()) {
            QueueRequestModel next = queued.get(0);
            ContentValues playingCv = new ContentValues();
            playingCv.put(COL_Q_STATUS, QueueRequestModel.STATUS_PLAYING);
            db.update(TABLE_QUEUE, playingCv, COL_Q_ID + " = ?", new String[]{String.valueOf(next.getId())});
            next.setStatus(QueueRequestModel.STATUS_PLAYING);
            return next;
        }
        return null;
    }

    public void playSpecificRequestNow(int requestId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues finishedCv = new ContentValues();
        finishedCv.put(COL_Q_STATUS, QueueRequestModel.STATUS_FINISHED);
        db.update(TABLE_QUEUE, finishedCv, COL_Q_STATUS + " = ?", new String[]{QueueRequestModel.STATUS_PLAYING});

        ContentValues playingCv = new ContentValues();
        playingCv.put(COL_Q_STATUS, QueueRequestModel.STATUS_PLAYING);
        db.update(TABLE_QUEUE, playingCv, COL_Q_ID + " = ?", new String[]{String.valueOf(requestId)});
    }

    public void resetAndSeedDemoData() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_QUEUE, null, null);
        seedInitialDemoQueue(db);
    }

    private QueueRequestModel cursorToQueueModel(Cursor c) {
        QueueRequestModel m = new QueueRequestModel();
        m.setId(c.getInt(c.getColumnIndexOrThrow(COL_Q_ID)));
        m.setSongId(c.getInt(c.getColumnIndexOrThrow(COL_Q_SONG_ID)));
        m.setSongTitle(c.getString(c.getColumnIndexOrThrow(COL_Q_TITLE)));
        m.setArtist(c.getString(c.getColumnIndexOrThrow(COL_Q_ARTIST)));
        m.setGenre(c.getString(c.getColumnIndexOrThrow(COL_Q_GENRE)));
        m.setDurationSeconds(c.getInt(c.getColumnIndexOrThrow(COL_Q_DURATION)));
        m.setRequesterName(c.getString(c.getColumnIndexOrThrow(COL_Q_REQUESTER)));
        m.setTableNumber(c.getString(c.getColumnIndexOrThrow(COL_Q_TABLE)));
        m.setNotes(c.getString(c.getColumnIndexOrThrow(COL_Q_NOTES)));
        m.setVotes(c.getInt(c.getColumnIndexOrThrow(COL_Q_VOTES)));
        m.setUpvotedByMe(c.getInt(c.getColumnIndexOrThrow(COL_Q_UPVOTED)) == 1);
        m.setMyRequest(c.getInt(c.getColumnIndexOrThrow(COL_Q_MINE)) == 1);
        m.setStatus(c.getString(c.getColumnIndexOrThrow(COL_Q_STATUS)));
        m.setCreatedAt(c.getString(c.getColumnIndexOrThrow(COL_Q_CREATED)));
        return m;
    }
}
