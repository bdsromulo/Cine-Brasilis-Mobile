package br.com.cinebrasilis.modelo;

import java.io.Serializable;

public class ItemEstante implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TIPO_QUERO_VER = "QUERO_VER";
    public static final String TIPO_JA_VI = "JA_VI";

    private Long id;
    private String usuarioEmail;
    private Long filmeId;
    private Filme filme;
    private String tipo;
    private int notaPessoal;
    private long dataMarcacao;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsuarioEmail() {
        return usuarioEmail;
    }

    public void setUsuarioEmail(String usuarioEmail) {
        this.usuarioEmail = usuarioEmail;
    }

    public Long getFilmeId() {
        return filmeId;
    }

    public void setFilmeId(Long filmeId) {
        this.filmeId = filmeId;
    }

    public Filme getFilme() {
        return filme;
    }

    public void setFilme(Filme filme) {
        this.filme = filme;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public int getNotaPessoal() {
        return notaPessoal;
    }

    public void setNotaPessoal(int notaPessoal) {
        this.notaPessoal = notaPessoal;
    }

    public long getDataMarcacao() {
        return dataMarcacao;
    }

    public void setDataMarcacao(long dataMarcacao) {
        this.dataMarcacao = dataMarcacao;
    }

    @Override
    public String toString() {
        return (filme != null ? filme.getTitulo() : "Filme #" + filmeId) + " [" + tipo + "]";
    }
}
