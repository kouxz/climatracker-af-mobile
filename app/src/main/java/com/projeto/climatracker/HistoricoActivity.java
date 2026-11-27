package com.projeto.climatracker;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoricoActivity extends AppCompatActivity {

    private TextView tvVazio;
    private ConsultaAdapter adapter;
    private final List<ConsultaClima> listaConsultas = new ArrayList<>();
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historico);

        RecyclerView recyclerHistorico = findViewById(R.id.recyclerHistorico);
        tvVazio = findViewById(R.id.tvVazio);

        db = FirebaseFirestore.getInstance();

        adapter = new ConsultaAdapter(listaConsultas, new ConsultaAdapter.OnConsultaActionListener() {
            @Override
            public void onCurtoClique(ConsultaClima consulta) {
                exibirDialogoEdicao(consulta);
            }

            @Override
            public void onLongoClique(ConsultaClima consulta) {
                exibirDialogoExclusao(consulta);
            }
        });

        recyclerHistorico.setLayoutManager(new LinearLayoutManager(this));
        recyclerHistorico.setAdapter(adapter);

        carregarConsultasFirestore();
    }

    private void carregarConsultasFirestore() {
        db.collection("consultas_clima")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    listaConsultas.clear();
                    for (var doc : queryDocumentSnapshots.getDocuments()) {
                        var consulta = doc.toObject(ConsultaClima.class);
                        if (consulta != null) {
                            listaConsultas.add(consulta);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    tvVazio.setVisibility(listaConsultas.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erro ao carregar histórico: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

    private void exibirDialogoEdicao(ConsultaClima consulta) {
        var container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(48, 24, 48, 12);

        var tvDetalhes = new TextView(this);
        tvDetalhes.setText(String.format(Locale.US,
                "Data: %s\nTemperatura: %.1f °C (Sensação %.1f °C)\nCondição: %s | Vento: %.1f km/h\nCoordenadas: %.5f, %.5f\n",
                consulta.getDataHora(), consulta.getTemperatura(), consulta.getSensacaoTermica(),
                consulta.getCondicaoTempo(), consulta.getVelocidadeVento(),
                consulta.getLatitude(), consulta.getLongitude()));

        var etEditarObs = new EditText(this);
        etEditarObs.setHint("Editar observação");
        etEditarObs.setText(consulta.getObservacao());

        var cbEditarFav = new CheckBox(this);
        cbEditarFav.setText("Marcar como favorita");
        cbEditarFav.setChecked(consulta.isFavorito());

        container.addView(tvDetalhes);
        container.addView(etEditarObs);
        container.addView(cbEditarFav);

        new AlertDialog.Builder(this)
                .setTitle("Visualizar / Editar Consulta")
                .setView(container)
                .setPositiveButton("Salvar Alterações", (dialog, which) -> {
                    var novaObs = etEditarObs.getText().toString().trim();
                    if (novaObs.isEmpty()) novaObs = "Sem observações.";
                    var novoFav = cbEditarFav.isChecked();

                    db.collection("consultas_clima").document(consulta.getId())
                            .update("observacao", novaObs, "favorito", novoFav)
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Registro atualizado!", Toast.LENGTH_SHORT).show();
                                carregarConsultasFirestore();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Erro ao atualizar: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                            );
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void exibirDialogoExclusao(ConsultaClima consulta) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir Consulta")
                .setMessage("Deseja realmente excluir o registro de " + consulta.getDataHora() + "?")
                .setPositiveButton("Excluir", (dialog, which) ->
                        db.collection("consultas_clima").document(consulta.getId())
                                .delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Consulta excluída!", Toast.LENGTH_SHORT).show();
                                    carregarConsultasFirestore();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Erro ao excluir: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                                )
                )
                .setNegativeButton("Cancelar", null)
                .show();
    }
}