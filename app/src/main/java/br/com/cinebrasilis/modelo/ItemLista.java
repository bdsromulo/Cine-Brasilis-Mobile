package br.com.cinebrasilis.modelo;

import java.io.Serializable;

public class ItemLista implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long listaId;
    private Long filmeId;
    private Filme filme;
    private int ordem;
    private String comentario;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getListaId() {
        return listaId;
    }

    public void setListaId(Long listaId) {
        this.listaId = listaId;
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

    public int getOrdem() {
        return ordem;
    }

    public void setOrdem(int ordem) {
        this.ordem = ordem;
    }

    public String getComentario() {
        return comentario != null ? comentario : "";
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    @Override
    public String toString() {
        return ordem + ". " + (filme != null ? filme.getTitulo() : "Filme #" + filmeId);
    }
}
