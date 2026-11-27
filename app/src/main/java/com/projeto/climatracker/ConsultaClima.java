package com.projeto.climatracker;

import com.google.firebase.firestore.DocumentId;

public class ConsultaClima {

    @DocumentId
    private String id;
    private String dataHora;
    private long timestamp;
    private double latitude;
    private double longitude;
    private double temperatura;
    private double sensacaoTermica;
    private String condicaoTempo;
    private double velocidadeVento;
    private String observacao;
    private boolean favorito;

    public ConsultaClima() {
        // Construtor vazio obrigatório para desserialização do Cloud Firestore
    }

    public ConsultaClima(String dataHora, long timestamp, double latitude, double longitude,
                         double temperatura, double sensacaoTermica, String condicaoTempo,
                         double velocidadeVento, String observacao, boolean favorito) {
        this.dataHora = dataHora;
        this.timestamp = timestamp;
        this.latitude = latitude;
        this.longitude = longitude;
        this.temperatura = temperatura;
        this.sensacaoTermica = sensacaoTermica;
        this.condicaoTempo = condicaoTempo;
        this.velocidadeVento = velocidadeVento;
        this.observacao = observacao;
        this.favorito = favorito;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDataHora() { return dataHora; }
    public void setDataHora(String dataHora) { this.dataHora = dataHora; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getTemperatura() { return temperatura; }
    public void setTemperatura(double temperatura) { this.temperatura = temperatura; }

    public double getSensacaoTermica() { return sensacaoTermica; }
    public void setSensacaoTermica(double sensacaoTermica) { this.sensacaoTermica = sensacaoTermica; }

    public String getCondicaoTempo() { return condicaoTempo; }
    public void setCondicaoTempo(String condicaoTempo) { this.condicaoTempo = condicaoTempo; }

    public double getVelocidadeVento() { return velocidadeVento; }
    public void setVelocidadeVento(double velocidadeVento) { this.velocidadeVento = velocidadeVento; }

    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }

    public boolean isFavorito() { return favorito; }
    public void setFavorito(boolean favorito) { this.favorito = favorito; }
}