package com.example.gastosapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;


public class MainActivity extends AppCompatActivity {

    LinearLayout cardGastos, cardCategorias;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cardGastos = findViewById(R.id.cardGastos);
        cardCategorias = findViewById(R.id.cardCategorias);

        cardGastos.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, GastosActivity.class));
        });

        cardCategorias.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, CategoriasActivity.class));
        });
    }

}