package com.example.gastosapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "gastos.db";
    public static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE categorias (" +
                        "id INTEGER PRIMARY KEY, " +
                        "nombre TEXT)"
        );

        db.execSQL(
                "CREATE TABLE gastos (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "descripcion TEXT, " +
                        "monto REAL, " +
                        "fecha TEXT DEFAULT CURRENT_TIMESTAMP, " +
                        "categoriaId INTEGER, " +
                        "sincronizado INTEGER DEFAULT 0)"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}
}

