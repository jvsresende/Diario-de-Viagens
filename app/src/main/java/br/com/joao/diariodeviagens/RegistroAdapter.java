package br.com.joao.diariodeviagens;

import android.content.Context;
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

    private final LayoutInflater inflater;
    private final List<RegistroModel> registros;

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
        holder.imgMiniatura.setImageResource(R.drawable.ic_foto_placeholder);

        return convertView;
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
