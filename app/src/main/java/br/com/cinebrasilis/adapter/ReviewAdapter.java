package br.com.cinebrasilis.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.RatingBar;
import android.widget.TextView;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.Review;

public class ReviewAdapter extends BaseAdapter {

    private final List<Review> reviews;
    private final Activity activity;

    public ReviewAdapter(List<Review> reviews, Activity activity) {
        this.reviews = reviews;
        this.activity = activity;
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
            linha = inflater.inflate(R.layout.item_review, parent, false);
        }

        Review r = reviews.get(position);

        TextView cabecalho = (TextView) linha.findViewById(R.id.item_review_cabecalho);
        RatingBar rating = (RatingBar) linha.findViewById(R.id.item_review_rating);
        TextView texto = (TextView) linha.findViewById(R.id.item_review_texto);
        TextView status = (TextView) linha.findViewById(R.id.item_review_status);

        cabecalho.setText(r.getCuradorNome() + " • " + (r.getDataPublicacao() != null ? r.getDataPublicacao() : ""));
        rating.setRating(r.getNota());
        texto.setText(r.getTexto());

        if (Review.SITUACAO_DENUNCIADA.equalsIgnoreCase(r.getSituacao())) {
            status.setText("⚠ Em análise pela moderação (" + r.getQuantidadeDenuncias() + " denúncia(s)) • Clique longo para denunciar");
        } else {
            status.setText("Clique longo sobre a review para denunciar");
        }

        return linha;
    }
}
