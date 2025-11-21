package com.example.gastosapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.example.gastosapp.GastosActivity;
import com.example.gastosapp.R;
import com.example.gastosapp.models.Gasto;

import java.util.List;

public class GastoAdapter extends ArrayAdapter<Gasto> {

    Context context;

    public GastoAdapter(Context context, List<Gasto> gastos){
        super(context, 0, gastos);
        this.context = context;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent){
        if(convertView == null){
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.gasto_item, parent, false);
        }

        Gasto g = getItem(position);

        TextView txtDesc = convertView.findViewById(R.id.txtDesc);
        TextView txtMonto = convertView.findViewById(R.id.txtMonto);
        TextView txtCategoria = convertView.findViewById(R.id.txtCategoria);
        TextView txtFecha = convertView.findViewById(R.id.txtFecha);

        Button btnEditar = convertView.findViewById(R.id.btnEditar);
        Button btnEliminar = convertView.findViewById(R.id.btnEliminar);

        txtDesc.setText(g.getDescripcion());
        txtMonto.setText("Monto: $" + g.getMonto());
        txtCategoria.setText("Categoría: " + g.getCategoria());

        String fechaLimpia = g.getFecha().replace("T", " ").substring(0, 16);
        txtFecha.setText("Fecha: " + fechaLimpia);


        btnEditar.setOnClickListener(v -> {
            ((GastosActivity) context).mostrarDialogoEditar(g);
        });


        btnEliminar.setOnClickListener(v -> {
            ((GastosActivity) context).eliminarGasto(g.getId());
        });

        return convertView;
    }
}
