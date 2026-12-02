package br.com.joao.diariodeviagens;

import android.content.Context;
import android.graphics.Bitmap;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import br.com.joao.diariodeviagens.Model.RegistroModel;

public class RegistroAdapter extends BaseAdapter {

    private static final int TAMANHO_MINIATURA_PX = 200;
    private static final int LIMITE_CACHE_KB = 4 * 1024;

    private final LayoutInflater inflater;
    private final List<RegistroModel> registros;
    // Cache em memória (até 4 MB) para evitar decodificar miniaturas do disco a cada rolagem.
    private final LruCache<String, Bitmap> cacheMiniaturas = new LruCache<String, Bitmap>(LIMITE_CACHE_KB) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount() / 1024;
        }
    };

    public RegistroAdapter(Context context, List<RegistroModel> registros) {
        this.inflater = LayoutInflater.from(context);
        this.registros = new ArrayList<>(registros);
    }

    public void atualizarLista(List<RegistroModel> novaLista) {
        registros.clear();
        if (novaLista != null) {
            registros.addAll(novaLista);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return registros.size();
    }

    @Override
    public RegistroModel getItem(int position) {
        return registros.get(position);
    }

    @Override
    public long getItemId(int position) {
        return registros.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        // Reutiliza a View reciclada pela ListView (padrão ViewHolder) para evitar inflar o XML toda vez.
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_registro, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        RegistroModel registro = getItem(position);
        holder.txtTitulo.setText(registro.getTitulo());
        holder.txtLocal.setText(registro.getLocal());
        holder.txtData.setText(registro.getData());
        holder.ratingAvaliacao.setRating(registro.getAvaliacao());

        Bitmap miniatura = obterMiniatura(registro.getCaminhoFoto());
        if (miniatura != null) {
            holder.imgMiniatura.setImageBitmap(miniatura);
        } else {
            holder.imgMiniatura.setImageResource(R.drawable.ic_foto_placeholder);
        }

        return convertView;
    }

    private Bitmap obterMiniatura(String caminhoFoto) {
        if (TextUtils.isEmpty(caminhoFoto)) {
            return null;
        }

        Bitmap emCache = cacheMiniaturas.get(caminhoFoto);
        if (emCache != null && !emCache.isRecycled()) {
            return emCache;
        }

        Bitmap carregada = ImagemHelper.carregarBitmapRedimensionado(
                caminhoFoto,
                TAMANHO_MINIATURA_PX,
                TAMANHO_MINIATURA_PX
        );
        if (carregada != null) {
            cacheMiniaturas.put(caminhoFoto, carregada);
        }
        return carregada;
    }

    private static class ViewHolder {
        final ImageView imgMiniatura;
        final TextView txtTitulo;
        final TextView txtLocal;
        final TextView txtData;
        final RatingBar ratingAvaliacao;

        ViewHolder(View itemView) {
            imgMiniatura = itemView.findViewById(R.id.imgMiniatura);
            txtTitulo = itemView.findViewById(R.id.txtItemTitulo);
            txtLocal = itemView.findViewById(R.id.txtItemLocal);
            txtData = itemView.findViewById(R.id.txtItemData);
            ratingAvaliacao = itemView.findViewById(R.id.ratingItem);
        }
    }
}
