package br.com.joao.diariodeviagens;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.text.TextUtils;

import java.io.File;
import java.io.IOException;

public final class ImagemHelper {

    private ImagemHelper() {
    }

    public static Bitmap carregarBitmapRedimensionado(String caminhoArquivo, int larguraDesejada, int alturaDesejada) {
        if (TextUtils.isEmpty(caminhoArquivo)) {
            return null;
        }

        File arquivo = new File(caminhoArquivo);
        if (!arquivo.exists() || arquivo.length() == 0) {
            return null;
        }

        // Lê primeiro apenas as dimensões para calcular o fator de redução e evitar OutOfMemoryError.
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(caminhoArquivo, opcoes);

        if (opcoes.outWidth <= 0 || opcoes.outHeight <= 0) {
            return null;
        }

        opcoes.inSampleSize = calcularInSampleSize(opcoes, larguraDesejada, alturaDesejada);
        opcoes.inJustDecodeBounds = false;

        Bitmap bitmap = BitmapFactory.decodeFile(caminhoArquivo, opcoes);
        if (bitmap == null) {
            return null;
        }

        return corrigirOrientacao(caminhoArquivo, bitmap);
    }

    private static int calcularInSampleSize(BitmapFactory.Options opcoes, int larguraReq, int alturaReq) {
        int altura = opcoes.outHeight;
        int largura = opcoes.outWidth;
        int inSampleSize = 1;

        if (altura > alturaReq || largura > larguraReq) {
            int metadeAltura = altura / 2;
            int metadeLargura = largura / 2;

            while ((metadeAltura / inSampleSize) >= alturaReq
                    && (metadeLargura / inSampleSize) >= larguraReq) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    // Corrige a rotação de fotos tiradas em pé usando os metadados EXIF da câmera.
    private static Bitmap corrigirOrientacao(String caminhoArquivo, Bitmap bitmap) {
        int graus = 0;
        try {
            ExifInterface exif = new ExifInterface(caminhoArquivo);
            int orientacao = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );
            if (orientacao == ExifInterface.ORIENTATION_ROTATE_90) {
                graus = 90;
            } else if (orientacao == ExifInterface.ORIENTATION_ROTATE_180) {
                graus = 180;
            } else if (orientacao == ExifInterface.ORIENTATION_ROTATE_270) {
                graus = 270;
            }
        } catch (IOException ignored) {
            return bitmap;
        }

        if (graus == 0) {
            return bitmap;
        }

        Matrix matrix = new Matrix();
        matrix.postRotate(graus);
        Bitmap rotacionado = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true
        );
        if (rotacionado != bitmap) {
            bitmap.recycle();
        }
        return rotacionado;
    }
}
