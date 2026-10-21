package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.dao.UsuarioDAO;
import br.com.cinebrasilis.helper.CadastroHelper;
import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class CadastroActivity extends Activity {

    private CadastroHelper helper;
    private UsuarioDAO usuarioDAO;
    private SessaoManager sessaoManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cadastro);

        this.helper = new CadastroHelper(this);
        this.usuarioDAO = new UsuarioDAO(this);
        this.sessaoManager = new SessaoManager(this);

        Button btnCadastrar = (Button) findViewById(R.id.btn_cadastrar);
        Button btnVoltar = (Button) findViewById(R.id.btn_voltar_login);

        btnCadastrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!helper.validarCampos()) {
                    return;
                }
                if (usuarioDAO.emailJaCadastrado(helper.getEmail())) {
                    helper.definirErroEmailJaCadastrado();
                    return;
                }

                boolean criado = usuarioDAO.inserirNovoUsuario(
                        helper.getNome(),
                        helper.getEmail(),
                        helper.getSenha()
                );

                if (criado) {
                    Usuario novo = usuarioDAO.buscarPorEmail(helper.getEmail());
                    if (novo != null) {
                        sessaoManager.salvarSessao(novo);
                    }
                    Toast.makeText(CadastroActivity.this,
                            "Conta criada com sucesso com o perfil Usuário!",
                            Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(CadastroActivity.this, CatalogoActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(CadastroActivity.this,
                            "Não foi possível concluir o cadastro.",
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        btnVoltar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}
