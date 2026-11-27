package com.projeto.climatracker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class ConsultaAdapter extends RecyclerView.Adapter<ConsultaAdapter.ConsultaViewHolder> {

    public interface OnConsultaActionListener {
        void onCurtoClique(ConsultaClima consulta);
        void onLongoClique(ConsultaClima consulta);
    }

    private final List<ConsultaClima> listaConsultas;
    private final OnConsultaActionListener listener;

    public ConsultaAdapter(List<ConsultaClima> listaConsultas, OnConsultaActionListener listener) {
        this.listaConsultas = listaConsultas;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ConsultaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        var view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_consulta, parent, false);
        return new ConsultaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ConsultaViewHolder holder, int position) {
        var item = listaConsultas.get(position);

        holder.tvDataHora.setText(item.getDataHora());
        holder.tvFavorito.setVisibility(item.isFavorito() ? View.VISIBLE : View.GONE);
        holder.tvClima.setText(String.format(Locale.US,
                "%.1f °C (Sensação %.1f °C) • %s • Vento %.1f km/h",
                item.getTemperatura(), item.getSensacaoTermica(),
                item.getCondicaoTempo(), item.getVelocidadeVento()));
        holder.tvCoordenadas.setText(String.format(Locale.US,
                "Latitude: %.5f | Longitude: %.5f", item.getLatitude(), item.getLongitude()));
        holder.tvObservacao.setText("Observação: " + item.getObservacao());

        holder.itemView.setOnClickListener(v -> listener.onCurtoClique(item));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onLongoClique(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return listaConsultas.size();
    }

    static class ConsultaViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDataHora, tvFavorito, tvClima, tvCoordenadas, tvObservacao;

        ConsultaViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDataHora = itemView.findViewById(R.id.tvItemDataHora);
            tvFavorito = itemView.findViewById(R.id.tvItemFavorito);
            tvClima = itemView.findViewById(R.id.tvItemClima);
            tvCoordenadas = itemView.findViewById(R.id.tvItemCoordenadas);
            tvObservacao = itemView.findViewById(R.id.tvItemObservacao);
        }
    }
}