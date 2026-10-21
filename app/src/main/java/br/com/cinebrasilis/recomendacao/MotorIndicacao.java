package br.com.cinebrasilis.recomendacao;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import br.com.cinebrasilis.dao.EstanteDAO;
import br.com.cinebrasilis.dao.FilmeDAO;
import br.com.cinebrasilis.dao.IndicacaoDAO;
import br.com.cinebrasilis.dao.UsuarioDAO;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ItemEstante;
import br.com.cinebrasilis.modelo.Usuario;

/**
 * Motor de Recomendacao (UC6 - Fluxos 2 e 4):
 * 1. Monta os filmes candidatos da fonte escolhida (lista de curador, genero ou catalogo completo),
 *    excluindo os marcados como "Ja vi" e os indicados nos ultimos 7 dias.
 * 2. Calcula o peso de cada candidato combinando:
 *    - Generos preferidos do usuario (+3.0 por genero coincidente)
 *    - Nota media dos curadores (+notaMedia * 1.2)
 *    - Presenca na aba "Quero ver" da estante (+4.0)
 * 3. Sorteia um filme proporcionalmente ao peso calculado.
 */
public class MotorIndicacao {

    private final FilmeDAO filmeDAO;
    private final EstanteDAO estanteDAO;
    private final IndicacaoDAO indicacaoDAO;
    private final UsuarioDAO usuarioDAO;
    private final Random random = new Random();

    public MotorIndicacao(Context context) {
        this.filmeDAO = new FilmeDAO(context);
        this.estanteDAO = new EstanteDAO(context);
        this.indicacaoDAO = new IndicacaoDAO(context);
        this.usuarioDAO = new UsuarioDAO(context);
    }

    public List<Filme> obterCandidatosElegiveis(String usuarioEmail, String generoFiltro, Long listaCuradoriaId) {
        List<Filme> brutos = filmeDAO.listarCandidatosPorFonte(generoFiltro, listaCuradoriaId);
        Set<Long> jaVistos = estanteDAO.listarIdsPorTipo(usuarioEmail, ItemEstante.TIPO_JA_VI);
        Set<Long> indicadosRecentes = indicacaoDAO.listarFilmesIndicadosUltimos7Dias(usuarioEmail);

        List<Filme> elegiveis = new ArrayList<Filme>();
        for (Filme f : brutos) {
            if (!jaVistos.contains(f.getId()) && !indicadosRecentes.contains(f.getId())) {
                elegiveis.add(f);
            }
        }
        return elegiveis;
    }

    public Filme sortearFilmePonderado(String usuarioEmail, List<Filme> candidatos) {
        if (candidatos == null || candidatos.isEmpty()) {
            return null;
        }

        Usuario usuario = usuarioDAO.buscarPorEmail(usuarioEmail);
        List<String> generosPref = usuario != null ? usuario.getListaGenerosPreferidos() : new ArrayList<String>();
        Set<Long> queroVerIds = estanteDAO.listarIdsPorTipo(usuarioEmail, ItemEstante.TIPO_QUERO_VER);

        double[] pesos = new double[candidatos.size()];
        double somaPesos = 0.0;

        for (int i = 0; i < candidatos.size(); i++) {
            Filme f = candidatos.get(i);
            double peso = 1.0;

            // Peso por generos preferidos do usuario
            String generosFilme = f.getGenero() != null ? f.getGenero().toLowerCase() : "";
            for (String gPref : generosPref) {
                if (!gPref.isEmpty() && generosFilme.contains(gPref.toLowerCase())) {
                    peso += 3.0;
                }
            }

            // Peso pela nota media dos curadores
            if (f.getNotaMedia() > 0) {
                peso += f.getNotaMedia() * 1.2;
            }

            // Bonus se o filme esta marcado em "Quero ver" na estante pessoal
            if (queroVerIds.contains(f.getId())) {
                peso += 4.0;
            }

            pesos[i] = peso;
            somaPesos += peso;
        }

        double sorteio = random.nextDouble() * somaPesos;
        double acumulado = 0.0;
        for (int i = 0; i < candidatos.size(); i++) {
            acumulado += pesos[i];
            if (sorteio <= acumulado) {
                return candidatos.get(i);
            }
        }
        return candidatos.get(candidatos.size() - 1);
    }
}
