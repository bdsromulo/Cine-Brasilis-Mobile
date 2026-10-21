package br.com.cinebrasilis.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ItemEstante;
import br.com.cinebrasilis.sync.PosterLoader;

public class EstanteAdapter extends BaseAdapter {

    private final List<ItemEstante> itens;
    private final Activity activity;

    public EstanteAdapter(List<ItemEstante> itens, Activity activity) {
        this.itens = itens;
        this.activity = activity;
    }

    @Override
    public int getCount() {
        return itens.size();
    }

    @Override
    public Object getItem(int position) {
        return itens.get(position);
    }

    @Override
    public long getItemId(int position) {
        return itens.get(position).getFilmeId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View linha = convertView;
        if (linha == null) {
            LayoutInflater inflater = activity.getLayoutInflater();
            linha = inflater.inflate(R.layout.item_estante, parent, false);
        }

        ItemEstante item = itens.get(position);
        Filme f = item.getFilme();

        ImageView poster = (ImageView) linha.findViewById(R.id.item_estante_poster);
        TextView titulo = (TextView) linha.findViewById(R.id.item_estante_titulo);
        TextView subtitulo = (TextView) linha.findViewById(R.id.item_estante_subtitulo);
        RatingBar rating = (RatingBar) linha.findViewById(R.id.item_estante_rating);

        if (f != null) {
            titulo.setText(f.getTitulo());
            subtitulo.setText(f.getAno() + " • Dir.: " + f.getDiretor() + " • " + f.getGenero());
            PosterLoader.carregarPoster(activity, f.getPosterUrl(), f.getTitulo(), poster);
        } else {
            titulo.setText("Filme #" + item.getFilmeId());
            subtitulo.setText("");
        }

        if (ItemEstante.TIPO_JA_VI.equals(item.getTipo())) {
            rating.setVisibility(View.VISIBLE);
            rating.setRating(item.getNotaPessoal());
        } else {
            rating.setVisibility(View.GONE);
        }

        return linha;
    }
}
