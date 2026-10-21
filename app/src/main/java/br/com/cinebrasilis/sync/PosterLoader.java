package br.com.cinebrasilis.sync;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Carregador assincrono de posteres com cache em memoria e cache local em arquivos
 * no armazenamento interno do dispositivo (UC4 - Fluxo 2).
 */
public class PosterLoader {

    private static final LruCache<String, Bitmap> MEM_CACHE = new LruCache<String, Bitmap>(60);
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public static void carregarPoster(final Context context, final String posterUrl, final String tituloFilme, final ImageView imageView) {
        imageView.setTag(posterUrl);
        Bitmap placeholder = gerarPosterPlaceholder(tituloFilme);
        imageView.setImageBitmap(placeholder);

        if (posterUrl == null || posterUrl.trim().isEmpty()) {
            return;
        }

        Bitmap emMemoria = MEM_CACHE.get(posterUrl);
        if (emMemoria != null) {
            imageView.setImageBitmap(emMemoria);
            return;
        }

        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    File dirCache = new File(context.getCacheDir(), "posters");
                    if (!dirCache.exists()) {
                        dirCache.mkdirs();
                    }
                    String nomeArquivo = "poster_" + Math.abs(posterUrl.hashCode()) + ".jpg";
                    File arquivoCache = new File(dirCache, nomeArquivo);

                    Bitmap bitmap = null;
                    if (arquivoCache.exists() && arquivoCache.length() > 0) {
                        bitmap = BitmapFactory.decodeFile(arquivoCache.getAbsolutePath());
                    }

                    if (bitmap == null) {
                        URL url = new URL(posterUrl);
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setConnectTimeout(4500);
                        conn.setReadTimeout(4500);
                        conn.setDoInput(true);
                        conn.connect();
                        if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                            InputStream is = conn.getInputStream();
                            bitmap = BitmapFactory.decodeStream(is);
                            is.close();
                            if (bitmap != null) {
                                FileOutputStream fos = new FileOutputStream(arquivoCache);
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos);
                                fos.flush();
                                fos.close();
                            }
                        }
                        conn.disconnect();
                    }

                    if (bitmap != null) {
                        final Bitmap finalBmp = bitmap;
                        MEM_CACHE.put(posterUrl, finalBmp);
                        MAIN_HANDLER.post(new Runnable() {
                            @Override
                            public void run() {
                                Object tag = imageView.getTag();
                                if (tag != null && tag.equals(posterUrl)) {
                                    imageView.setImageBitmap(finalBmp);
                                }
                            }
                        });
                    }
                } catch (Exception ignored) {
                    // Sem conexao ou imagem indisponivel: mantem o poster estilizado local
                }
            }
        });
    }

    public static Bitmap gerarPosterPlaceholder(String titulo) {
        int width = 180;
        int height = 260;
        Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        int hash = titulo != null ? Math.abs(titulo.hashCode()) : 0;
        int[][] paletas = {
                {Color.parseColor("#0D3B2E"), Color.parseColor("#1D6F42")},
                {Color.parseColor("#1B2A4A"), Color.parseColor("#2E5077")},
                {Color.parseColor("#4A2511"), Color.parseColor("#8C4A27")},
                {Color.parseColor("#2D1E3E"), Color.parseColor("#5C3C82")},
                {Color.parseColor("#1F3A3D"), Color.parseColor("#3B6978")}
        };
        int[] cores = paletas[hash % paletas.length];

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setShader(new LinearGradient(0, 0, width, height, cores[0], cores[1], Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, width, height), 12, 12, bgPaint);

        // Moldura dourada sutil
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);
        borderPaint.setColor(Color.parseColor("#D4AF37"));
        canvas.drawRoundRect(new RectF(6, 6, width - 6, height - 6), 8, 8, borderPaint);

        // Cabecalho CINEBRASILIS
        Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        badgePaint.setColor(Color.parseColor("#F4C430"));
        badgePaint.setTextSize(14f);
        badgePaint.setTextAlign(Paint.Align.CENTER);
        badgePaint.setFakeBoldText(true);
        canvas.drawText("CINEBRASILIS", width / 2f, 34f, badgePaint);

        // Iniciais ou titulo resumido
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(18f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);

        String limpo = (titulo != null && !titulo.trim().isEmpty()) ? titulo.trim() : "Cinema Nacional";
        String[] palavras = limpo.split("\\s+");
        float y = 115f;
        StringBuilder linhaAtual = new StringBuilder();
        int linhasImpressas = 0;
        for (String p : palavras) {
            if (linhaAtual.length() + p.length() + 1 <= 13) {
                if (linhaAtual.length() > 0) linhaAtual.append(" ");
                linhaAtual.append(p);
            } else {
                if (linhaAtual.length() > 0) {
                    canvas.drawText(linhaAtual.toString(), width / 2f, y, textPaint);
                    y += 24f;
                    linhasImpressas++;
                }
                linhaAtual = new StringBuilder(p.length() > 13 ? p.substring(0, 12) + "." : p);
                if (linhasImpressas >= 3) break;
            }
        }
        if (linhasImpressas < 4 && linhaAtual.length() > 0) {
            canvas.drawText(linhaAtual.toString(), width / 2f, y, textPaint);
        }

        return bmp;
    }
}
