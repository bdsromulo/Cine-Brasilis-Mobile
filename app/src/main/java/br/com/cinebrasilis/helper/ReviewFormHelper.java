package br.com.cinebrasilis.helper;

import android.app.Activity;
import android.widget.EditText;
import android.widget.RatingBar;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.Review;

public class ReviewFormHelper {

    private final RatingBar campoNota;
    private final EditText campoTexto;

    public ReviewFormHelper(Activity activity) {
        this.campoNota = (RatingBar) activity.findViewById(R.id.review_form_nota);
        this.campoTexto = (EditText) activity.findViewById(R.id.review_form_texto);
    }

    public void colocaReviewNoFormulario(Review review) {
        if (review == null) return;
        campoNota.setRating(review.getNota());
        campoTexto.setText(review.getTexto());
    }

    public boolean validarReview() {
        int nota = getNota();
        String texto = getTexto();
        if (nota < 1 || nota > 5) {
            campoTexto.setError("Selecione uma nota entre 1 e 5 estrelas");
            return false;
        }
        if (texto.length() < 50) {
            campoTexto.setError("O texto da review deve ter no mínimo 50 caracteres (atual: " + texto.length() + ")");
            campoTexto.requestFocus();
            return false;
        }
        return true;
    }

    public int getNota() {
        int n = Math.round(campoNota.getRating());
        if (n < 1) n = 1;
        if (n > 5) n = 5;
        return n;
    }

    public String getTexto() {
        return campoTexto.getText().toString().trim();
    }
}
