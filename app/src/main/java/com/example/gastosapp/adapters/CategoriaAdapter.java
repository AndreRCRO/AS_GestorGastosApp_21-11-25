package com.example.gastosapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.example.gastosapp.CategoriasActivity;
import com.example.gastosapp.R;
import com.example.gastosapp.models.Categoria;

import java.util.List;

public class CategoriaAdapter extends ArrayAdapter<Categoria> {

    Context context;

    public CategoriaAdapter(Context context, List<Categoria> categorias){
        super(context, 0, categorias);
        this.context = context;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent){
        if(convertView == null){
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_categoria, parent, false);
        }

        Categoria categoria = getItem(position);

        TextView txtNombre = convertView.findViewById(R.id.txtNombreItemCategoria);
        Button btnEditar = convertView.findViewById(R.id.btnEditarCategoria);
        Button btnEliminar = convertView.findViewById(R.id.btnEliminarCategoria);

        txtNombre.setText(categoria.getNombre());

        btnEditar.setOnClickListener(v -> {
            ((CategoriasActivity) context).mostrarDialogoEditarCategoria(categoria);
        });

        btnEliminar.setOnClickListener(v -> {
            ((CategoriasActivity) context).eliminarCategoria(categoria.getId());
        });

        return convertView;
    }
}
