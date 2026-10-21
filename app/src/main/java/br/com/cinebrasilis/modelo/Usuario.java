package br.com.cinebrasilis.modelo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String PERFIL_USUARIO = "USUARIO";
    public static final String PERFIL_CURADOR = "CURADOR";
    public static final String PERFIL_ADMINISTRADOR = "ADMINISTRADOR";

    public static final String SITUACAO_ATIVO = "ativo";
    public static final String SITUACAO_INATIVO = "inativo";

    private Long id;
    private String email;
    private String senha;
    private String nome;
    private String perfil;
    private String biografia;
    private String foto;
    private String generosPreferidos;
    private String situacao;

    public Usuario() {
        this.perfil = PERFIL_USUARIO;
        this.situacao = SITUACAO_ATIVO;
        this.generosPreferidos = "";
        this.biografia = "";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getPerfil() {
        return perfil;
    }

    public void setPerfil(String perfil) {
        this.perfil = perfil;
    }

    public String getBiografia() {
        return biografia;
    }

    public void setBiografia(String biografia) {
        this.biografia = biografia;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public String getGenerosPreferidos() {
        return generosPreferidos != null ? generosPreferidos : "";
    }

    public void setGenerosPreferidos(String generosPreferidos) {
        this.generosPreferidos = generosPreferidos;
    }

    public List<String> getListaGenerosPreferidos() {
        List<String> lista = new ArrayList<String>();
        if (generosPreferidos != null && !generosPreferidos.trim().isEmpty()) {
            String[] partes = generosPreferidos.split(",");
            for (String p : partes) {
                String limpo = p.trim();
                if (!limpo.isEmpty()) {
                    lista.add(limpo);
                }
            }
        }
        return lista;
    }

    public void setListaGenerosPreferidos(List<String> generos) {
        if (generos == null || generos.isEmpty()) {
            this.generosPreferidos = "";
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < generos.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(generos.get(i));
            }
            this.generosPreferidos = sb.toString();
        }
    }

    public String getSituacao() {
        return situacao;
    }

    public void setSituacao(String situacao) {
        this.situacao = situacao;
    }

    public boolean isAtivo() {
        return SITUACAO_ATIVO.equalsIgnoreCase(situacao);
    }

    public boolean isCurador() {
        return PERFIL_CURADOR.equalsIgnoreCase(perfil);
    }

    public boolean isAdministrador() {
        return PERFIL_ADMINISTRADOR.equalsIgnoreCase(perfil);
    }

    @Override
    public String toString() {
        return nome + " (" + email + ") - " + perfil + " [" + situacao + "]";
    }
}
