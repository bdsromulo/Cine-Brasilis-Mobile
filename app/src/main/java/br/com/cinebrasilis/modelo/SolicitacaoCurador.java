package br.com.cinebrasilis.modelo;

import java.io.Serializable;

public class SolicitacaoCurador implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String SITUACAO_PENDENTE = "pendente";
    public static final String SITUACAO_APROVADA = "aprovada";
    public static final String SITUACAO_RECUSADA = "recusada";

    private Long id;
    private String usuarioEmail;
    private String usuarioNome;
    private String biografia;
    private String justificativa;
    private String situacao;
    private String dataSolicitacao;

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

    public String getUsuarioNome() {
        return usuarioNome;
    }

    public void setUsuarioNome(String usuarioNome) {
        this.usuarioNome = usuarioNome;
    }

    public String getBiografia() {
        return biografia;
    }

    public void setBiografia(String biografia) {
        this.biografia = biografia;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public void setJustificativa(String justificativa) {
        this.justificativa = justificativa;
    }

    public String getSituacao() {
        return situacao;
    }

    public void setSituacao(String situacao) {
        this.situacao = situacao;
    }

    public String getDataSolicitacao() {
        return dataSolicitacao;
    }

    public void setDataSolicitacao(String dataSolicitacao) {
        this.dataSolicitacao = dataSolicitacao;
    }

    @Override
    public String toString() {
        return usuarioNome + " (" + usuarioEmail + ") - " + situacao;
    }
}
