package br.com.cinebrasilis.adapter;

import android.app.Activity;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.Usuario;

public class UsuarioAdminAdapter extends BaseAdapter {

    private final List<Usuario> usuarios;
    private final Activity activity;

    public UsuarioAdminAdapter(List<Usuario> usuarios, Activity activity) {
        this.usuarios = usuarios;
        this.activity = activity;
    }

    @Override
    public int getCount() {
        return usuarios.size();
    }

    @Override
    public Object getItem(int position) {
        return usuarios.get(position);
    }

    @Override
    public long getItemId(int position) {
        return usuarios.get(position).getId() != null ? usuarios.get(position).getId() : position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View linha = convertView;
        if (linha == null) {
            LayoutInflater inflater = activity.getLayoutInflater();
            linha = inflater.inflate(R.layout.item_usuario_admin, parent, false);
        }

        Usuario u = usuarios.get(position);

        TextView nome = (TextView) linha.findViewById(R.id.item_usr_nome);
        TextView email = (TextView) linha.findViewById(R.id.item_usr_email);
        TextView perfilSituacao = (TextView) linha.findViewById(R.id.item_usr_perfil_situacao);

        nome.setText(u.getNome());
        email.setText(u.getEmail());
        perfilSituacao.setText("Perfil: " + u.getPerfil() + " • Situação: " + u.getSituacao().toUpperCase());

        if (u.isAtivo()) {
            perfilSituacao.setTextColor(Color.parseColor("#0D3B2E"));
        } else {
            perfilSituacao.setTextColor(Color.parseColor("#C0392B"));
        }

        return linha;
    }
}
