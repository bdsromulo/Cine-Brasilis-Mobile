package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.dao.SolicitacaoDAO;
import br.com.cinebrasilis.modelo.SolicitacaoCurador;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class SolicitacaoCuradorActivity extends Activity {

    private SolicitacaoDAO solicitacaoDAO;
    private SessaoManager sessaoManager;

    private TextView txtSituacaoAtual;
    private EditText campoBiografia;
    private EditText campoJustificativa;
    private Button btnEnviar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_solicitacao_curador);

        this.solicitacaoDAO = new SolicitacaoDAO(this);
        this.sessaoManager = new SessaoManager(this);

        txtSituacaoAtual = (TextView) findViewById(R.id.solicitacao_situacao_atual);
        campoBiografia = (EditText) findViewById(R.id.solicitacao_biografia);
        campoJustificativa = (EditText) findViewById(R.id.solicitacao_justificativa);
        btnEnviar = (Button) findViewById(R.id.btn_enviar_solicitacao);

        atualizarTelaComUltimaSolicitacao();

        btnEnviar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enviarSolicitacao();
            }
        });
    }

    private void atualizarTelaComUltimaSolicitacao() {
        String email = sessaoManager.getEmailUsuario();
        SolicitacaoCurador ultima = solicitacaoDAO.buscarUltimaPorUsuario(email);

        if (ultima == null) {
            txtSituacaoAtual.setText("Situação da última solicitação: Nenhuma solicitação enviada.");
            btnEnviar.setEnabled(true);
        } else {
            txtSituacaoAtual.setText("Situação da última solicitação (" + ultima.getDataSolicitacao() + "): "
                    + ultima.getSituacao().toUpperCase());
            campoBiografia.setText(ultima.getBiografia());
            campoJustificativa.setText(ultima.getJustificativa());

            // Pre-condicao UC7: nao possuir solicitacao pendente
            if (SolicitacaoCurador.SITUACAO_PENDENTE.equalsIgnoreCase(ultima.getSituacao())) {
                btnEnviar.setEnabled(false);
                btnEnviar.setText("Solicitação pendente de avaliação");
            } else {
                btnEnviar.setEnabled(true);
                btnEnviar.setText("Enviar nova solicitação");
            }
        }
    }

    private void enviarSolicitacao() {
        String bio = campoBiografia.getText().toString().trim();
        String just = campoJustificativa.getText().toString().trim();

        if (bio.isEmpty()) {
            campoBiografia.setError("Preencha sua biografia");
            return;
        }
        if (just.isEmpty()) {
            campoJustificativa.setError("Preencha sua justificativa");
            return;
        }

        boolean enviado = solicitacaoDAO.enviarSolicitacao(
                sessaoManager.getEmailUsuario(),
                sessaoManager.getNomeUsuario(),
                bio,
                just
        );

        if (enviado) {
            Toast.makeText(this,
                    "Solicitação registrada com a situação 'pendente'!",
                    Toast.LENGTH_LONG).show();
            atualizarTelaComUltimaSolicitacao();
        } else {
            Toast.makeText(this,
                    "Você já possui uma solicitação pendente.",
                    Toast.LENGTH_LONG).show();
        }
    }
}
