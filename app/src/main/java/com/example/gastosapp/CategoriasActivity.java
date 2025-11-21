package com.example.gastosapp;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.StrictMode;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gastosapp.adapters.CategoriaAdapter;
import com.example.gastosapp.models.Categoria;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class CategoriasActivity extends AppCompatActivity {

    ListView lvCategorias;
    EditText txtNombreCategoria;
    Button btnAgregarCategoria;

    ArrayList<Categoria> lista = new ArrayList<>();

    String apiUrl = "http://192.168.249.1:5196/api/categorias";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categorias);

        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder().permitAll().build());

        lvCategorias    = findViewById(R.id.lvCategorias);
        txtNombreCategoria = findViewById(R.id.txtNombreCategoria);
        btnAgregarCategoria = findViewById(R.id.btnAgregarCategoria);

        cargarCategorias();

        btnAgregarCategoria.setOnClickListener(v -> agregarCategoria());
    }

    private void cargarCategorias() {

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        try {
            URL url = new URL(apiUrl);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
            StringBuilder respuesta = new StringBuilder();
            String linea;

            while ((linea = reader.readLine()) != null) {
                respuesta.append(linea);
            }

            JSONArray jsonArray = new JSONArray(respuesta.toString());

            db.execSQL("DELETE FROM categorias");

            lista.clear();

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                Categoria c = new Categoria();
                c.setId(obj.getInt("id"));
                c.setNombre(obj.getString("nombre"));

                db.execSQL("INSERT INTO categorias (id, nombre) VALUES (?, ?)",
                        new Object[]{c.getId(), c.getNombre()});

                lista.add(c);
            }

            CategoriaAdapter adapter = new CategoriaAdapter(this, lista);
            lvCategorias.setAdapter(adapter);

        } catch (Exception e) {
            Toast.makeText(this, "No hay internet. Cargando categorías locales...", Toast.LENGTH_SHORT).show();

            cargarCategoriasLocal();
        }
    }

    private void cargarCategoriasLocal() {
        lista.clear();

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT * FROM categorias", null);

        while (cursor.moveToNext()) {
            Categoria c = new Categoria();
            c.setId(cursor.getInt(0));
            c.setNombre(cursor.getString(1));
            lista.add(c);
        }

        cursor.close();

        CategoriaAdapter adapter = new CategoriaAdapter(this, lista);
        lvCategorias.setAdapter(adapter);
    }


    private void agregarCategoria(){
        try{
            URL url = new URL(apiUrl);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("POST");
            con.setRequestProperty("Accept", "application/json");
            con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            con.setDoOutput(true);

            JSONObject nuevo = new JSONObject();
            nuevo.put("nombre", txtNombreCategoria.getText().toString());

            con.getOutputStream().write(nuevo.toString().getBytes("UTF-8"));

            int respuesta = con.getResponseCode();

            if (respuesta == HttpURLConnection.HTTP_BAD_REQUEST) {
                BufferedReader errorReader = new BufferedReader(new InputStreamReader(con.getErrorStream()));
                StringBuilder errorResponse = new StringBuilder();
                String line;

                while ((line = errorReader.readLine()) != null) {
                    errorResponse.append(line);
                }

                Toast.makeText(this, "Error 400: " + errorResponse.toString(), Toast.LENGTH_LONG).show();
                return;
            }

            if(respuesta == HttpURLConnection.HTTP_CREATED || respuesta == HttpURLConnection.HTTP_OK){
                Toast.makeText(this, "Categoría agregada", Toast.LENGTH_SHORT).show();
                txtNombreCategoria.setText("");
                cargarCategorias();
            }else{
                Toast.makeText(this, "Error al agregar categoría. Código: " + respuesta, Toast.LENGTH_LONG).show();
            }

        }catch(Exception e){
            Toast.makeText(this, "EXCEPCIÓN: " + e.getMessage(), Toast.LENGTH_LONG).show();

        }
    }

    public void mostrarDialogoEditarCategoria(Categoria categoria) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Editar categoría");

        View view = getLayoutInflater().inflate(R.layout.dialog_editar_categoria, null);
        builder.setView(view);

        EditText txtEditNombre = view.findViewById(R.id.txtEditarNombreCategoria);
        txtEditNombre.setText(categoria.getNombre());

        builder.setPositiveButton("Guardar", (dialog, which) -> {
            editarCategoria(categoria.getId(), txtEditNombre.getText().toString());
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void editarCategoria(int id, String nombre) {
        try {
            URL url = new URL(apiUrl + "/" + id);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("PUT");
            con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            con.setDoOutput(true);

            JSONObject json = new JSONObject();
            json.put("id", id);
            json.put("nombre", nombre);

            con.getOutputStream().write(json.toString().getBytes("UTF-8"));

            int resp = con.getResponseCode();

            if (resp == HttpURLConnection.HTTP_OK) {
                Toast.makeText(this, "Categoría actualizada", Toast.LENGTH_SHORT).show();
                cargarCategorias();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error al editar: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    public void eliminarCategoria(int id) {
        try {
            URL url = new URL(apiUrl + "/" + id);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("DELETE");

            int resp = con.getResponseCode();

            if (resp == HttpURLConnection.HTTP_OK) {
                Toast.makeText(this, "Categoría eliminada", Toast.LENGTH_SHORT).show();
                cargarCategorias();
            }
            else if (resp == HttpURLConnection.HTTP_CONFLICT) { // 409
                BufferedReader reader = new BufferedReader(new InputStreamReader(con.getErrorStream()));
                StringBuilder errorMsg = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    errorMsg.append(line);
                }

                Toast.makeText(this, "No puedes eliminar una categoría con gastos enlazados", Toast.LENGTH_LONG).show();
            }
            else {
                Toast.makeText(this, "Error al eliminar. Código: " + resp, Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            Toast.makeText(this, "EXCEPCIÓN: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }


}