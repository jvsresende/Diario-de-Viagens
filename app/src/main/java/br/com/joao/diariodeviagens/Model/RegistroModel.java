package br.com.joao.diariodeviagens.Model;

import java.io.Serializable;

// Implementa Serializable para permitir enviar o objeto entre Activities via Intent.putExtra.
public class RegistroModel implements Serializable {

    private static final long serialVersionUID = 1L;

    private long id;
    private String titulo;
    private String local;
    private String data;
    private String observacoes;
    private String caminhoFoto;
    // Double (objeto) em vez de double primitivo para representar null quando não houver GPS.
    private Double latitude;
    private Double longitude;
    private String caminhoAudio;
    private int avaliacao;

    public RegistroModel() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getLocal() {
        return local;
    }

    public void setLocal(String local) {
        this.local = local;
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public String getCaminhoFoto() {
        return caminhoFoto;
    }

    public void setCaminhoFoto(String caminhoFoto) {
        this.caminhoFoto = caminhoFoto;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getCaminhoAudio() {
        return caminhoAudio;
    }

    public void setCaminhoAudio(String caminhoAudio) {
        this.caminhoAudio = caminhoAudio;
    }

    public int getAvaliacao() {
        return avaliacao;
    }

    public void setAvaliacao(int avaliacao) {
        // Garante que a nota fique sempre dentro da faixa de 0 a 5 estrelas.
        if (avaliacao < 0) {
            this.avaliacao = 0;
        } else if (avaliacao > 5) {
            this.avaliacao = 5;
        } else {
            this.avaliacao = avaliacao;
        }
    }

    public boolean temCoordenadas() {
        return latitude != null && longitude != null;
    }
}
