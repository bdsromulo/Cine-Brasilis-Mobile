package br.com.cinebrasilis.modelo;

import java.io.Serializable;

public class Indicacao implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String RESPOSTA_QUERO_VER = "QUERO_VER";
    public static final String RESPOSTA_JA_VI = "JA_VI";
    public static final String RESPOSTA_OUTRA = "OUTRA";

    private Long id;
    private String usuarioEmail;
    private Long filmeId;
    private String fonte;
    private String resposta;
    private long timestamp;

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

    public String getFonte() {
        return fonte;
    }

    public void setFonte(String fonte) {
        this.fonte = fonte;
    }

    public String getResposta() {
        return resposta;
    }

    public void setResposta(String resposta) {
        this.resposta = resposta;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
