package br.com.cinebrasilis.modelo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class ListaCuradoria implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String SITUACAO_RASCUNHO = "rascunho";
    public static final String SITUACAO_PUBLICADA = "publicada";

    private Long id;
    private String curadorEmail;
    private String curadorNome;
    private String titulo;
    private String descricao;
    private String situacao;
    private int quantidadeFilmes;
    private List<ItemLista> itens = new ArrayList<ItemLista>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getSituacao() {
        return situacao;
    }

    public void setSituacao(String situacao) {
        this.situacao = situacao;
    }

    public int getQuantidadeFilmes() {
        return quantidadeFilmes;
    }

    public void setQuantidadeFilmes(int quantidadeFilmes) {
        this.quantidadeFilmes = quantidadeFilmes;
    }

    public List<ItemLista> getItens() {
        return itens;
    }

    public void setItens(List<ItemLista> itens) {
        this.itens = itens;
    }

    @Override
    public String toString() {
        return titulo + " (por " + curadorNome + " - " + quantidadeFilmes + " filmes)";
    }
}
