package br.com.cinebrasilis.modelo;

import java.io.Serializable;

public class Review implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String SITUACAO_ATIVA = "ativa";
    public static final String SITUACAO_DENUNCIADA = "denunciada";
    public static final String SITUACAO_OCULTA = "oculta";

    private Long id;
    private Long filmeId;
    private String filmeTitulo;
    private String curadorEmail;
    private String curadorNome;
    private int nota;
    private String texto;
    private String situacao;
    private String motivoDenuncia;
    private int quantidadeDenuncias;
    private String dataPublicacao;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFilmeId() {
        return filmeId;
    }

    public void setFilmeId(Long filmeId) {
        this.filmeId = filmeId;
    }

    public String getFilmeTitulo() {
        return filmeTitulo;
    }

    public void setFilmeTitulo(String filmeTitulo) {
        this.filmeTitulo = filmeTitulo;
    }

    public String getCuradorEmail() {
        return curadorEmail;
    }

    public void setCuradorEmail(String curadorEmail) {
        this.curadorEmail = curadorEmail;
    }

    public String getCuradorNome() {
        return curadorNome;
    }

    public void setCuradorNome(String curadorNome) {
        this.curadorNome = curadorNome;
    }

    public int getNota() {
        return nota;
    }

    public void setNota(int nota) {
        this.nota = nota;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public String getSituacao() {
        return situacao;
    }

    public void setSituacao(String situacao) {
        this.situacao = situacao;
    }

    public String getMotivoDenuncia() {
        return motivoDenuncia;
    }

    public void setMotivoDenuncia(String motivoDenuncia) {
        this.motivoDenuncia = motivoDenuncia;
    }

    public int getQuantidadeDenuncias() {
        return quantidadeDenuncias;
    }

    public void setQuantidadeDenuncias(int quantidadeDenuncias) {
        this.quantidadeDenuncias = quantidadeDenuncias;
    }

    public String getDataPublicacao() {
        return dataPublicacao;
    }

    public void setDataPublicacao(String dataPublicacao) {
        this.dataPublicacao = dataPublicacao;
    }

    @Override
    public String toString() {
        return curadorNome + " (" + nota + "/5): " + texto;
    }
}
