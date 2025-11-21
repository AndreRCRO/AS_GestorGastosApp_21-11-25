package com.example.gastosapp;

import androidx.appcompat.app.AppCompatActivity;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.StrictMode;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.gastosapp.adapters.GastoAdapter;
import com.example.gastosapp.DatabaseHelper;
import com.example.gastosapp.models.Categoria;
import com.example.gastosapp.models.Gasto;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class GastosActivity extends AppCompatActivity {

    ListView listView;
    Spinner spinnerCategorias;
    EditText txtDescripcion, txtMonto;
    Button btnAgregar;

    ArrayList<Gasto> lista = new ArrayList<>();
    ArrayList<Categoria> categorias = new ArrayList<>();

    int categoriaSeleccionadaId = -1;

    String apiGastos = "http://192.168.249.1:5196/api/gastos";
    String apiCategorias = "http://192.168.249.1:5196/api/categorias";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gastos);

        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder().permitAll().build());

        listView = findViewById(R.id.lvGastos);
        spinnerCategorias = findViewById(R.id.spinnerCategorias);
        txtDescripcion = findViewById(R.id.txtDescripcion);
        txtMonto = findViewById(R.id.txtMonto);
        btnAgregar = findViewById(R.id.btnAgregar);

        cargarCategorias();
        cargarGastos();
        sincronizarGastosPendientes();

        btnAgregar.setOnClickListener(v -> agregarGasto());
    }

    private void cargarCategorias() {
        try {
            URL url = new URL(apiCategorias);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
            StringBuilder respuesta = new StringBuilder();
            String linea;

            while ((linea = reader.readLine()) != null) {
                respuesta.append(linea);
            }

            JSONArray jsonArray = new JSONArray(respuesta.toString());

            DatabaseHelper dbHelper = new DatabaseHelper(this);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            db.execSQL("DELETE FROM categorias");
            categorias.clear();

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                Categoria c = new Categoria();
                c.setId(obj.getInt("id"));
                c.setNombre(obj.getString("nombre"));

                db.execSQL("INSERT INTO categorias (id, nombre) VALUES (?, ?)",
                        new Object[]{c.getId(), c.getNombre()}
                );

                categorias.add(c);
            }

            mostrarCategoriasEnSpinner();

        } catch (Exception e) {
            Toast.makeText(this, "Sin conexión - cargando categorías locales", Toast.LENGTH_LONG).show();
            cargarCategoriasLocal();
        }
    }

    private void cargarCategoriasLocal() {
        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        categorias.clear();

        Cursor cursor = db.rawQuery("SELECT id, nombre FROM categorias", null);

        while (cursor.moveToNext()) {
            Categoria c = new Categoria();
            c.setId(cursor.getInt(0));
            c.setNombre(cursor.getString(1));
            categorias.add(c);
        }

        cursor.close();

        mostrarCategoriasEnSpinner();
    }

    private void mostrarCategoriasEnSpinner() {
        ArrayAdapter<Categoria> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categorias
        );

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategorias.setAdapter(adapter);

        spinnerCategorias.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, android.view.View view, int i, long l) {
                categoriaSeleccionadaId = categorias.get(i).getId();
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) { }
        });
    }

    private void cargarGastos() {
        if (verificarConexion()) {
            cargarGastosAPI();
        } else {
            cargarGastosLocal();
            Toast.makeText(this, "Mostrando datos offline", Toast.LENGTH_LONG).show();
        }
    }

    private void cargarGastosAPI() {
        lista.clear();
        try {
            URL url = new URL(apiGastos);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
            StringBuilder respuesta = new StringBuilder();
            String linea;

            while ((linea = reader.readLine()) != null) {
                respuesta.append(linea);
            }

            JSONArray jsonArray = new JSONArray(respuesta.toString());

            DatabaseHelper dbHelper = new DatabaseHelper(this);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            db.execSQL("DELETE FROM gastos WHERE sincronizado = 1");

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                Gasto g = new Gasto();
                g.setId(obj.getInt("id"));
                g.setDescripcion(obj.getString("descripcion"));
                g.setMonto(obj.getDouble("monto"));
                g.setFecha(obj.getString("fecha"));

                int categoriaId = -1;
                String categoriaNombre = "Sin categoría";

                if (!obj.isNull("categoria")) {
                    JSONObject catObj = obj.getJSONObject("categoria");
                    categoriaId = catObj.getInt("id");
                    categoriaNombre = catObj.getString("nombre");
                }

                g.setCategoria(categoriaNombre);

                db.execSQL(
                        "INSERT OR REPLACE INTO gastos (id, descripcion, monto, fecha, categoriaId, sincronizado) " +
                                "VALUES (?, ?, ?, ?, ?, 1)",
                        new Object[]{
                                g.getId(),
                                g.getDescripcion(),
                                g.getMonto(),
                                g.getFecha(),
                                categoriaId
                        }
                );

                lista.add(g);
            }

            listView.setAdapter(new GastoAdapter(this, lista));

        } catch (Exception e) {
            Toast.makeText(this, "Error cargando gastos API", Toast.LENGTH_LONG).show();
            cargarGastosLocal();
        }
    }

    private void cargarGastosLocal() {
        lista.clear();

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT g.id, g.descripcion, g.monto, g.fecha, IFNULL(c.nombre, 'Sin categoría') " +
                        "FROM gastos g LEFT JOIN categorias c ON g.categoriaId = c.id", null);

        while (cursor.moveToNext()) {
            Gasto g = new Gasto();
            g.setId(cursor.getInt(0));
            g.setDescripcion(cursor.getString(1));
            g.setMonto(cursor.getDouble(2));
            g.setFecha(cursor.getString(3));
            g.setCategoria(cursor.getString(4));

            lista.add(g);
        }

        cursor.close();
        listView.setAdapter(new GastoAdapter(this, lista));
    }


    private void editarGasto(int id, String descripcion, double monto) {
        if (!verificarConexion()) {
            Toast.makeText(this, "No puedes editar gastos sin conexión a internet", Toast.LENGTH_LONG).show();
            return;
        }
        editarGastoAPI(id, descripcion, monto);
    }

    private void editarGastoAPI(int id, String descripcion, double monto) {
        try {
            URL url = new URL(apiGastos + "/" + id);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("PUT");
            con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            con.setDoOutput(true);

            JSONObject json = new JSONObject();
            json.put("id", id);
            json.put("descripcion", descripcion);
            json.put("monto", monto);
            json.put("categoriaId", categoriaSeleccionadaId);

            con.getOutputStream().write(json.toString().getBytes("UTF-8"));

            int respuesta = con.getResponseCode();

            if (respuesta == HttpURLConnection.HTTP_OK) {
                Toast.makeText(this, "Gasto actualizado", Toast.LENGTH_SHORT).show();
                cargarGastos();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error al editar: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    public void mostrarDialogoEditar(Gasto gasto) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Editar gasto");

        android.view.View view = getLayoutInflater().inflate(R.layout.dialog_editar_gasto, null);
        builder.setView(view);

        EditText txtDescEdit = view.findViewById(R.id.txtDescripcionEdit);
        EditText txtMontoEdit = view.findViewById(R.id.txtMontoEdit);

        txtDescEdit.setText(gasto.getDescripcion());
        txtMontoEdit.setText(String.valueOf(gasto.getMonto()));

        builder.setPositiveButton("Guardar", (dialog, which) -> {
            editarGasto(gasto.getId(),
                    txtDescEdit.getText().toString(),
                    Double.parseDouble(txtMontoEdit.getText().toString())
            );
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    public void eliminarGasto(int id) {
        try {
            URL url = new URL(apiGastos + "/" + id);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("DELETE");

            int respuesta = con.getResponseCode();

            if (respuesta == HttpURLConnection.HTTP_OK) {
                Toast.makeText(this, "Gasto eliminado", Toast.LENGTH_SHORT).show();
                cargarGastos();
            } else {
                Toast.makeText(this, "Error al eliminar. Código: " + respuesta, Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }


    private void agregarGasto() {

        boolean hayInternet = verificarConexion();

        if (hayInternet) {
            enviarAGastoAPI(
                    txtDescripcion.getText().toString(),
                    Double.parseDouble(txtMonto.getText().toString()),
                    categoriaSeleccionadaId,
                    -1
            );
        } else {
            guardarGastoLocal();
            Toast.makeText(this, "Gasto guardado offline", Toast.LENGTH_LONG).show();
        }
    }

    private void guardarGastoLocal() {
        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.execSQL(
                "INSERT INTO gastos (descripcion, monto, categoriaId, sincronizado) VALUES (?, ?, ?, 0)",
                new Object[]{
                        txtDescripcion.getText().toString(),
                        Double.parseDouble(txtMonto.getText().toString()),
                        categoriaSeleccionadaId
                }
        );

        txtDescripcion.setText("");
        txtMonto.setText("");

        cargarGastosLocal();
    }


    private void sincronizarGastosPendientes() {
        if (!verificarConexion()) return;

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT * FROM gastos WHERE sincronizado = 0", null);

        while (cursor.moveToNext()) {
            int id = cursor.getInt(0);
            String descripcion = cursor.getString(1);
            double monto = cursor.getDouble(2);
            int categoriaId = cursor.getInt(4);

            enviarAGastoAPI(descripcion, monto, categoriaId, id);
        }

        cursor.close();
    }

    private void enviarAGastoAPI(String descripcion, double monto, int categoriaId, Integer localId) {

        try {
            URL url = new URL(apiGastos);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "application/json");
            con.setDoOutput(true);

            JSONObject json = new JSONObject();
            json.put("descripcion", descripcion);
            json.put("monto", monto);
            json.put("categoriaId", categoriaId);

            con.getOutputStream().write(json.toString().getBytes("UTF-8"));

            int resp = con.getResponseCode();

            if (resp == 200 || resp == 201) {
                if (localId != -1) {
                    marcarComoSincronizado(localId);
                } else {
                    txtDescripcion.setText("");
                    txtMonto.setText("");
                }
                cargarGastos();
            }

        } catch (Exception ignored) {}
    }

    private void marcarComoSincronizado(int id) {
        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.execSQL("DELETE FROM gastos WHERE id = ?", new Object[]{id});
    }

    public boolean verificarConexion() {
        try {
            URL url = new URL("https://www.google.com");
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setConnectTimeout(3000);
            con.connect();
            return (con.getResponseCode() == 200);
        } catch (Exception e) {
            return false;
        }
    }
}