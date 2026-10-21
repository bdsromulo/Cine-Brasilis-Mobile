package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.SolicitacaoAdapter;
import br.com.cinebrasilis.adapter.UsuarioAdminAdapter;
import br.com.cinebrasilis.dao.SolicitacaoDAO;
import br.com.cinebrasilis.dao.UsuarioDAO;
import br.com.cinebrasilis.modelo.SolicitacaoCurador;
import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class AdminActivity extends Activity {

    private SolicitacaoDAO solicitacaoDAO;
    private UsuarioDAO usuarioDAO;
    private SessaoManager sessaoManager;

    private LinearLayout painelSolicitacoes;
    private LinearLayout painelUsuarios;
    private TextView txtStatusSolicitacoes;
    private EditText campoBuscaUsuario;
    private ListView listViewSolicitacoes;
    private ListView listViewUsuarios;

    private Usuario usuarioSelecionadoContexto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        this.solicitacaoDAO = new SolicitacaoDAO(this);
        this.usuarioDAO = new UsuarioDAO(this);
        this.sessaoManager = new SessaoManager(this);

        painelSolicitacoes = (LinearLayout) findViewById(R.id.painel_admin_solicitacoes);
        painelUsuarios = (LinearLayout) findViewById(R.id.painel_admin_usuarios);
        txtStatusSolicitacoes = (TextView) findViewById(R.id.admin_status_solicitacoes);
        campoBuscaUsuario = (EditText) findViewById(R.id.admin_busca_usuario);
        listViewSolicitacoes = (ListView) findViewById(R.id.lista_admin_solicitacoes);
        listViewUsuarios = (ListView) findViewById(R.id.lista_admin_usuarios);

        Button btnAbaSolicitacoes = (Button) findViewById(R.id.btn_admin_aba_solicitacoes);
        Button btnAbaUsuarios = (Button) findViewById(R.id.btn_admin_aba_usuarios);
        Button btnBuscarUsuario = (Button) findViewById(R.id.btn_admin_buscar_usuario);

        btnAbaSolicitacoes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                painelSolicitacoes.setVisibility(View.VISIBLE);
                painelUsuarios.setVisibility(View.GONE);
                carregarSolicitacoesPendentes();
            }
        });

        btnAbaUsuarios.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                painelSolicitacoes.setVisibility(View.GONE);
                painelUsuarios.setVisibility(View.VISIBLE);
                carregarListaUsuarios();
            }
        });

        btnBuscarUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                carregarListaUsuarios();
            }
        });

        // UC11 - Interface e Fluxo 4: Menu de contexto "Ativar/Desativar" na lista de usuarios
        registerForContextMenu(listViewUsuarios);
        listViewUsuarios.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                usuarioSelecionadoContexto = (Usuario) parent.getItemAtPosition(position);
                return false;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarSolicitacoesPendentes();
        carregarListaUsuarios();
    }

    private void carregarSolicitacoesPendentes() {
        List<SolicitacaoCurador> pendentes = solicitacaoDAO.listarPendentes();
        txtStatusSolicitacoes.setText("Solicitações de curadoria pendentes: " + pendentes.size());

        SolicitacaoAdapter adapter = new SolicitacaoAdapter(pendentes, this, new SolicitacaoAdapter.OnSolicitacaoActionListener() {
            @Override
            public void onAvaliar(SolicitacaoCurador solicitacao, boolean aprovar) {
                solicitacaoDAO.avaliarSolicitacao(solicitacao, aprovar);
                if (aprovar) {
                    Toast.makeText(AdminActivity.this,
                            "Solicitação aprovada! " + solicitacao.getUsuarioNome() + " agora possui perfil Curador.",
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(AdminActivity.this,
                            "Solicitação recusada.",
                            Toast.LENGTH_SHORT).show();
                }
                carregarSolicitacoesPendentes();
                carregarListaUsuarios();
            }
        });
        listViewSolicitacoes.setAdapter(adapter);
    }

    private void carregarListaUsuarios() {
        String termo = campoBuscaUsuario.getText().toString().trim();
        List<Usuario> usuarios = usuarioDAO.listarUsuarios(termo);
        UsuarioAdminAdapter adapter = new UsuarioAdminAdapter(usuarios, this);
        listViewUsuarios.setAdapter(adapter);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        if (usuarioSelecionadoContexto != null) {
            String acao = usuarioSelecionadoContexto.isAtivo() ? "Desativar conta" : "Ativar conta";
            MenuItem itemAcao = menu.add(acao);
            itemAcao.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    alternarSituacaoUsuario(usuarioSelecionadoContexto);
                    return true;
                }
            });
        }
        super.onCreateContextMenu(menu, v, menuInfo);
    }

    private void alternarSituacaoUsuario(Usuario alvo) {
        String emailLogado = sessaoManager.getEmailUsuario();

        // UC11 - Fluxo 4.A: Um Administrador nao podera desativar a sua propria conta
        if (emailLogado != null && emailLogado.equalsIgnoreCase(alvo.getEmail()) && alvo.isAtivo()) {
            Toast.makeText(this,
                    "Operação bloqueada: um Administrador não pode desativar a sua própria conta.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String novaSituacao = alvo.isAtivo() ? Usuario.SITUACAO_INATIVO : Usuario.SITUACAO_ATIVO;
        usuarioDAO.alterarSituacaoConta(alvo.getEmail(), novaSituacao);
        Toast.makeText(this,
                "Conta de " + alvo.getNome() + " alterada para: " + novaSituacao.toUpperCase(),
                Toast.LENGTH_SHORT).show();
        carregarListaUsuarios();
    }
}
