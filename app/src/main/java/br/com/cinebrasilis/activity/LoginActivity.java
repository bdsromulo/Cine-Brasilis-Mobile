package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.dao.UsuarioDAO;
import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.seguranca.SessaoManager;
import br.com.cinebrasilis.sync.SincronizadorManager;

public class LoginActivity extends Activity {

    private EditText campoEmail;
    private EditText campoSenha;
    private UsuarioDAO usuarioDAO;
    private SessaoManager sessaoManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        this.usuarioDAO = new UsuarioDAO(this);
        this.sessaoManager = new SessaoManager(this);

        // Se ja houver sessao mantida no dispositivo (UC1 - Pos-condicao), direciona direto
        if (sessaoManager.estaLogado()) {
            Usuario logado = usuarioDAO.buscarPorEmail(sessaoManager.getEmailUsuario());
            if (logado != null && logado.isAtivo()) {
                sessaoManager.salvarSessao(logado);
                direcionarPorPerfil(logado);
                return;
            } else {
                sessaoManager.encerrarSessao();
            }
        }

        campoEmail = (EditText) findViewById(R.id.login_email);
        campoSenha = (EditText) findViewById(R.id.login_senha);

        Button btnEntrar = (Button) findViewById(R.id.btn_entrar);
        Button btnCriarConta = (Button) findViewById(R.id.btn_criar_conta);
        Button btnDemoUsuario = (Button) findViewById(R.id.btn_demo_usuario);
        Button btnDemoCurador = (Button) findViewById(R.id.btn_demo_curador);
        Button btnDemoAdmin = (Button) findViewById(R.id.btn_demo_admin);

        btnEntrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                realizarLogin();
            }
        });

        btnCriarConta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, CadastroActivity.class);
                startActivity(intent);
            }
        });

        btnDemoUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                campoEmail.setText("usuario@cinebrasilis.com.br");
                campoSenha.setText("123456");
                realizarLogin();
            }
        });

        btnDemoCurador.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                campoEmail.setText("curador@cinebrasilis.com.br");
                campoSenha.setText("123456");
                realizarLogin();
            }
        });

        btnDemoAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                campoEmail.setText("admin@cinebrasilis.com.br");
                campoSenha.setText("123456");
                realizarLogin();
            }
        });
    }

    private void realizarLogin() {
        final String email = campoEmail.getText().toString().trim();
        final String senha = campoSenha.getText().toString();

        if (email.isEmpty()) {
            campoEmail.setError("Informe o e-mail");
            return;
        }
        if (senha.isEmpty()) {
            campoSenha.setError("Informe a senha");
            return;
        }

        // UC1 - Fluxo 2: atualiza as contas a partir do banco externo antes de validar (sem rede, usa o SQLite)
        final Button btnEntrar = (Button) findViewById(R.id.btn_entrar);
        if (!btnEntrar.isEnabled()) {
            return;
        }
        btnEntrar.setEnabled(false);
        btnEntrar.setText("Aguarde...");
        SincronizadorManager.sincronizar(this, new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) {
                    return;
                }
                btnEntrar.setEnabled(true);
                btnEntrar.setText("Entrar");
                validarCredenciais(email, senha);
            }
        });
    }

    private void validarCredenciais(String email, String senha) {
        Usuario usuario = usuarioDAO.autenticar(email, senha);
        if (usuario == null) {
            Toast.makeText(this, "E-mail ou senha inválidos.", Toast.LENGTH_LONG).show();
            return;
        }

        if (!usuario.isAtivo()) {
            Toast.makeText(this, "Esta conta encontra-se inativa. Contate o Administrador.", Toast.LENGTH_LONG).show();
            return;
        }

        sessaoManager.salvarSessao(usuario);
        Toast.makeText(this, "Bem-vindo(a), " + usuario.getNome() + " [" + usuario.getPerfil() + "]", Toast.LENGTH_SHORT).show();
        direcionarPorPerfil(usuario);
    }

    private void direcionarPorPerfil(Usuario usuario) {
        Intent intent = new Intent(this, CatalogoActivity.class);
        startActivity(intent);
        finish();
    }
}
