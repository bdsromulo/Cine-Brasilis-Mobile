package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.ModeracaoAdapter;
import br.com.cinebrasilis.dao.ReviewDAO;
import br.com.cinebrasilis.modelo.Review;

public class ModeracaoActivity extends Activity {

    private ReviewDAO reviewDAO;
    private TextView txtResumo;
    private ListView listViewDenunciadas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_moderacao);

        this.reviewDAO = new ReviewDAO(this);
        this.txtResumo = (TextView) findViewById(R.id.moderacao_resumo);
        this.listViewDenunciadas = (ListView) findViewById(R.id.lista_reviews_denunciadas);
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarReviewsDenunciadas();
    }

    private void carregarReviewsDenunciadas() {
        List<Review> denunciadas = reviewDAO.listarDenunciadas();
        txtResumo.setText("Reviews denunciadas pendentes de moderação: " + denunciadas.size());

        ModeracaoAdapter adapter = new ModeracaoAdapter(denunciadas, this, new ModeracaoAdapter.OnModeracaoActionListener() {
            @Override
            public void onDecisao(Review review, boolean ocultar) {
                reviewDAO.moderarReview(review.getId(), review.getFilmeId(), ocultar);
                if (ocultar) {
                    Toast.makeText(ModeracaoActivity.this,
                            "Review ocultada e nota média recalculada.",
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(ModeracaoActivity.this,
                            "Review mantida visível e denúncias encerradas.",
                            Toast.LENGTH_SHORT).show();
                }
                carregarReviewsDenunciadas();
            }
        });
        listViewDenunciadas.setAdapter(adapter);
    }
}
