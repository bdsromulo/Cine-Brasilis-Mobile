package br.com.cinebrasilis.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.SolicitacaoCurador;

public class SolicitacaoAdapter extends BaseAdapter {

    public interface OnSolicitacaoActionListener {
        void onAvaliar(SolicitacaoCurador solicitacao, boolean aprovar);
    }

    private final List<SolicitacaoCurador> solicitacoes;
    private final Activity activity;
    private final OnSolicitacaoActionListener listener;

    public SolicitacaoAdapter(List<SolicitacaoCurador> solicitacoes, Activity activity, OnSolicitacaoActionListener listener) {
        this.solicitacoes = solicitacoes;
        this.activity = activity;
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return solicitacoes.size();
    }

    @Override
    public Object getItem(int position) {
        return solicitacoes.get(position);
    }

    @Override
    public long getItemId(int position) {
        return solicitacoes.get(position).getId() != null ? solicitacoes.get(position).getId() : position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View linha = convertView;
        if (linha == null) {
            LayoutInflater inflater = activity.getLayoutInflater();
            linha = inflater.inflate(R.layout.item_solicitacao, parent, false);
        }

        final SolicitacaoCurador s = solicitacoes.get(position);

        TextView usuario = (TextView) linha.findViewById(R.id.item_sol_usuario);
        TextView biografia = (TextView) linha.findViewById(R.id.item_sol_biografia);
        TextView justificativa = (TextView) linha.findViewById(R.id.item_sol_justificativa);
        Button btnAprovar = (Button) linha.findViewById(R.id.btn_sol_aprovar);
        Button btnRecusar = (Button) linha.findViewById(R.id.btn_sol_recusar);

        usuario.setText(s.getUsuarioNome() + " (" + s.getUsuarioEmail() + ") • " + s.getDataSolicitacao());
        biografia.setText("Biografia: " + s.getBiografia());
        justificativa.setText("Justificativa: " + s.getJustificativa());

        btnAprovar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onAvaliar(s, true);
            }
        });

        btnRecusar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onAvaliar(s, false);
            }
        });

        return linha;
    }
}
