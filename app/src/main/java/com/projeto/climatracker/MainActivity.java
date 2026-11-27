package com.projeto.climatracker;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final DateTimeFormatter FORMATADOR_DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR"));

    private TextView tvCoordenadas, tvEnderecoAproximado, tvTemperatura, tvSensacao, tvCondicao, tvVento;
    private EditText etObservacao;
    private CheckBox cbFavorito;
    private ProgressBar progressBar;

    private FusedLocationProviderClient fusedLocationClient;
    private FirebaseFirestore db;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean consultaRealizada = false;
    private double ultimaLat, ultimaLon, ultimaTemp, ultimaSensacao, ultimoVento;
    private String ultimaCondicao = "";

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                var fineGranted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                var coarseGranted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));

                if (fineGranted || coarseGranted) {
                    capturarLocalizacaoEConsultar();
                } else {
                    tratarPermissaoNegada();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCoordenadas = findViewById(R.id.tvCoordenadas);
        tvEnderecoAproximado = findViewById(R.id.tvEnderecoAproximado);
        tvTemperatura = findViewById(R.id.tvTemperatura);
        tvSensacao = findViewById(R.id.tvSensacao);
        tvCondicao = findViewById(R.id.tvCondicao);
        tvVento = findViewById(R.id.tvVento);
        etObservacao = findViewById(R.id.etObservacao);
        cbFavorito = findViewById(R.id.cbFavorito);
        progressBar = findViewById(R.id.progressBar);

        Button btnAtualizarClima = findViewById(R.id.btnAtualizarClima);
        Button btnSalvarConsulta = findViewById(R.id.btnSalvarConsulta);
        Button btnVerHistorico = findViewById(R.id.btnVerHistorico);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        db = FirebaseFirestore.getInstance();

        btnAtualizarClima.setOnClickListener(v -> verificarPermissaoEIniciar());
        btnSalvarConsulta.setOnClickListener(v -> salvarConsultaNoFirebase());
        btnVerHistorico.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, HistoricoActivity.class))
        );

        verificarPermissaoEIniciar();
    }

    private void verificarPermissaoEIniciar() {
        var fineOk = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        var coarseOk = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (fineOk || coarseOk) {
            capturarLocalizacaoEConsultar();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void tratarPermissaoNegada() {
        tvCoordenadas.setText("Permissão de localização negada.");
        tvEnderecoAproximado.setText("Ative o GPS nas configurações para consultar o clima local.");
        new AlertDialog.Builder(this)
                .setTitle("Permissão Necessária")
                .setMessage("O aplicativo precisa acessar o GPS para obter sua latitude e longitude e buscar a previsão do tempo da sua região.")
                .setPositiveButton("Tentar Novamente", (dialog, which) -> verificarPermissaoEIniciar())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @SuppressLint("MissingPermission")
    private void capturarLocalizacaoEConsultar() {
        progressBar.setVisibility(View.VISIBLE);
        tvEnderecoAproximado.setText("Obtendo coordenadas via GPS...");

        var cancellationTokenSource = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.getToken())
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        ultimaLat = location.getLatitude();
                        ultimaLon = location.getLongitude();

                        tvCoordenadas.setText(String.format(Locale.US,
                                "Latitude: %.5f | Longitude: %.5f", ultimaLat, ultimaLon));

                        buscarNomeLocalAproximado(ultimaLat, ultimaLon);
                        consultarApiOpenMeteo(ultimaLat, ultimaLon);
                    } else {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Não foi possível obter a localização. Verifique se o GPS do aparelho está ligado.", Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(this, e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Erro ao acessar GPS: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    @SuppressWarnings("deprecation")
    private void buscarNomeLocalAproximado(double lat, double lon) {
        executorService.execute(() -> {
            try {
                var geocoder = new Geocoder(this, Locale.forLanguageTag("pt-BR"));
                var addresses = geocoder.getFromLocation(lat, lon, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    var addr = addresses.get(0);
                    var cidade = addr.getSubAdminArea() != null ? addr.getSubAdminArea() : addr.getLocality();
                    var estado = addr.getAdminArea();
                    var textoLocal = "Local aproximado: " + (cidade != null ? cidade : "Desconhecido")
                            + (estado != null ? " - " + estado : "");
                    mainHandler.post(() -> tvEnderecoAproximado.setText(textoLocal));
                }
            } catch (Exception ignored) {
                mainHandler.post(() -> tvEnderecoAproximado.setText("Local aproximado indisponível"));
            }
        });
    }

    private void consultarApiOpenMeteo(double lat, double lon) {
        if (!ClimaHelper.temInternet(this)) {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Sem conexão com a internet. Verifique seu Wi-Fi ou dados móveis.", Toast.LENGTH_LONG).show();
            return;
        }

        var urlString = String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.6f&longitude=%.6f&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto",
                lat, lon);

        executorService.execute(() -> {
            HttpURLConnection connection = null;
            try {
                var url = URI.create(urlString).toURL();
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(10_000);

                var responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    var response = new StringBuilder();
                    try (var reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }

                    var jsonRoot = new JSONObject(response.toString());
                    var current = jsonRoot.getJSONObject("current");

                    var temp = current.getDouble("temperature_2m");
                    var sensacao = current.getDouble("apparent_temperature");
                    var weatherCode = current.getInt("weather_code");
                    var vento = current.getDouble("wind_speed_10m");
                    var condicaoTexto = ClimaHelper.traduzirCodigoClima(weatherCode);

                    mainHandler.post(() -> {
                        progressBar.setVisibility(View.GONE);
                        ultimaTemp = temp;
                        ultimaSensacao = sensacao;
                        ultimaCondicao = condicaoTexto;
                        ultimoVento = vento;
                        consultaRealizada = true;

                        tvTemperatura.setText(String.format(Locale.US, "Temperatura atual: %.1f °C", temp));
                        tvSensacao.setText(String.format(Locale.US, "Sensação térmica: %.1f °C", sensacao));
                        tvCondicao.setText("Condição do tempo: " + condicaoTexto);
                        tvVento.setText(String.format(Locale.US, "Velocidade do vento: %.1f km/h", vento));
                    });
                } else {
                    mainHandler.post(() -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Falha na API Open-Meteo (Código HTTP " + responseCode + ")", Toast.LENGTH_LONG).show();
                    });
                }
            } catch (Exception e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Erro ao consultar API de clima: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private void salvarConsultaNoFirebase() {
        if (!consultaRealizada) {
            Toast.makeText(this, "Realize uma consulta climática primeiro antes de salvar.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!ClimaHelper.temInternet(this)) {
            Toast.makeText(this, "Sem internet para enviar os dados ao Firebase.", Toast.LENGTH_SHORT).show();
            return;
        }

        var obs = etObservacao.getText().toString().trim();
        if (obs.isEmpty()) {
            obs = "Sem observações.";
        }
        var favorito = cbFavorito.isChecked();

        var agoraTimestamp = Instant.now().toEpochMilli();
        var dataFormatada = LocalDateTime.now().format(FORMATADOR_DATA_HORA);

        var consulta = new ConsultaClima(
                dataFormatada,
                agoraTimestamp,
                ultimaLat,
                ultimaLon,
                ultimaTemp,
                ultimaSensacao,
                ultimaCondicao,
                ultimoVento,
                obs,
                favorito
        );

        db.collection("consultas_clima")
                .add(consulta)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Consulta salva com sucesso no Firebase!", Toast.LENGTH_SHORT).show();
                    etObservacao.setText("");
                    cbFavorito.setChecked(false);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erro ao salvar no Firebase: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}