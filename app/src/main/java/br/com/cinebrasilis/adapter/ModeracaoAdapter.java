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
import br.com.cinebrasilis.modelo.Review;

public class ModeracaoAdapter extends BaseAdapter {

    public interface OnModeracaoActionListener {
        void onDecisao(Review review, boolean ocultar);
    }

    private final List<Review> reviews;
    private final Activity activity;
    private final OnModeracaoActionListener listener;

    public ModeracaoAdapter(List<Review> reviews, Activity activity, OnModeracaoActionListener listener) {
        this.reviews = reviews;
        this.activity = activity;
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return reviews.size();
    }

    @Override
    public Object getItem(int position) {
        return reviews.get(position);
    }

    @Override
    public long getItemId(int position) {
        return reviews.get(position).getId() != null ? reviews.get(position).getId() : position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View linha = convertView;
        if (linha == null) {
            LayoutInflater inflater = activity.getLayoutInflater();
            linha = inflater.inflate(R.layout.item_moderacao, parent, false);
        }

        final Review r = reviews.get(position);

        TextView cabecalho = (TextView) linha.findViewById(R.id.item_mod_cabecalho);
        TextView motivo = (TextView) linha.findViewById(R.id.item_mod_motivo);
        TextView texto = (TextView) linha.findViewById(R.id.item_mod_texto);
        Button btnManter = (Button) linha.findViewById(R.id.btn_mod_manter);
        Button btnOcultar = (Button) linha.findViewById(R.id.btn_mod_ocultar);

        String nomeFilme = (r.getFilmeTitulo() != null && !r.getFilmeTitulo().isEmpty())
                ? r.getFilmeTitulo()
                : ("Filme #" + r.getFilmeId());

        cabecalho.setText("Filme: " + nomeFilme + "\nCurador: " + r.getCuradorNome() + " (Nota: " + r.getNota() + "/5)");
        motivo.setText("Motivo: " + (r.getMotivoDenuncia() != null ? r.getMotivoDenuncia() : "Outro")
                + " • Denúncias: " + r.getQuantidadeDenuncias());
        texto.setText(r.getTexto());

        btnManter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onDecisao(r, false);
            }
        });

        btnOcultar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onDecisao(r, true);
            }
        });

        return linha;
    }
}
