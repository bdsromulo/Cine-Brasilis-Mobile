package br.com.cinebrasilis.seguranca;

import android.content.Context;
import android.content.SharedPreferences;

import br.com.cinebrasilis.modelo.Usuario;

public class SessaoManager {

    private static final String PREF_NAME = "CineBrasilisSessao";
    private static final String KEY_LOGADO = "logado";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NOME = "nome";
    private static final String KEY_PERFIL = "perfil";

    private final SharedPreferences prefs;

    public SessaoManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void salvarSessao(Usuario usuario) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_LOGADO, true);
        editor.putString(KEY_EMAIL, usuario.getEmail());
        editor.putString(KEY_NOME, usuario.getNome());
        editor.putString(KEY_PERFIL, usuario.getPerfil());
        editor.apply();
    }

    public boolean estaLogado() {
        return prefs.getBoolean(KEY_LOGADO, false) && getEmailUsuario() != null;
    }

    public String getEmailUsuario() {
        return prefs.getString(KEY_EMAIL, null);
    }

    public String getNomeUsuario() {
        return prefs.getString(KEY_NOME, "Usuário");
    }

    public String getPerfilUsuario() {
        return prefs.getString(KEY_PERFIL, Usuario.PERFIL_USUARIO);
    }

    public boolean isCurador() {
        String p = getPerfilUsuario();
        return Usuario.PERFIL_CURADOR.equalsIgnoreCase(p);
    }

    public boolean isAdministrador() {
        String p = getPerfilUsuario();
        return Usuario.PERFIL_ADMINISTRADOR.equalsIgnoreCase(p);
    }

    public void encerrarSessao() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();
    }
}
