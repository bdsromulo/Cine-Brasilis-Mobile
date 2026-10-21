package br.com.cinebrasilis.helper;

import android.app.Activity;
import android.util.Patterns;
import android.widget.EditText;

import br.com.cinebrasilis.R;

public class CadastroHelper {

    private final EditText campoNome;
    private final EditText campoEmail;
    private final EditText campoSenha;
    private final EditText campoConfirmacaoSenha;

    public CadastroHelper(Activity activity) {
        this.campoNome = (EditText) activity.findViewById(R.id.cadastro_nome);
        this.campoEmail = (EditText) activity.findViewById(R.id.cadastro_email);
        this.campoSenha = (EditText) activity.findViewById(R.id.cadastro_senha);
        this.campoConfirmacaoSenha = (EditText) activity.findViewById(R.id.cadastro_confirmacao_senha);
    }

    public boolean validarCampos() {
        boolean valido = true;
        String nome = getNome();
        String email = getEmail();
        String senha = getSenha();
        String confirmacao = getConfirmacaoSenha();

        if (nome.isEmpty()) {
            campoNome.setError("Informe o seu nome");
            valido = false;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            campoEmail.setError("Informe um e-mail válido");
            valido = false;
        }
        if (senha.length() < 6) {
            campoSenha.setError("A senha deve ter no mínimo 6 caracteres");
            valido = false;
        }
        if (!senha.equals(confirmacao)) {
            campoConfirmacaoSenha.setError("A confirmação de senha não confere");
            valido = false;
        }
        return valido;
    }

    public void definirErroEmailJaCadastrado() {
        campoEmail.setError("Este e-mail já está cadastrado");
        campoEmail.requestFocus();
    }

    public String getNome() {
        return campoNome.getText().toString().trim();
    }

    public String getEmail() {
        return campoEmail.getText().toString().trim();
    }

    public String getSenha() {
        return campoSenha.getText().toString();
    }

    public String getConfirmacaoSenha() {
        return campoConfirmacaoSenha.getText().toString();
    }
}
