package br.com.joao.diariodeviagens;

import android.content.Intent;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import br.com.joao.diariodeviagens.DAO.RegistroDAO;
import br.com.joao.diariodeviagens.Model.RegistroModel;

public class MainActivity extends AppCompatActivity {

    private ListView listViewRegistros;
    private TextView txtListaVazia;
    private Button btnNovoRegistro;
    private Button btnAbrirMapa;

    private RegistroDAO registroDAO;
    private RegistroAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        registroDAO = new RegistroDAO(this);

        listViewRegistros = findViewById(R.id.listViewRegistros);
        txtListaVazia = findViewById(R.id.txtListaVazia);
        btnNovoRegistro = findViewById(R.id.btnNovoRegistro);
        btnAbrirMapa = findViewById(R.id.btnAbrirMapa);

        // Exibe automaticamente a mensagem de lista vazia quando o adapter não tiver itens.
        listViewRegistros.setEmptyView(txtListaVazia);

        adapter = new RegistroAdapter(this, new ArrayList<>());
        listViewRegistros.setAdapter(adapter);

        // Habilita o menu de contexto ao segurar o toque em um item da ListView.
        registerForContextMenu(listViewRegistros);

        listViewRegistros.setOnItemClickListener((parent, view, position, id) -> {
            RegistroModel selecionado = adapter.getItem(position);
            Intent intent = new Intent(this, RegistroActivity.class);
            intent.putExtra(RegistroActivity.EXTRA_REGISTRO, selecionado);
            startActivity(intent);
        });

        btnNovoRegistro.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegistroActivity.class);
            startActivity(intent);
        });

        btnAbrirMapa.setOnClickListener(v -> {
            Intent intent = new Intent(this, MapaActivity.class);
            startActivity(intent);
        });
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        if (v.getId() == R.id.listViewRegistros) {
            AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) menuInfo;
            RegistroModel registro = adapter.getItem(info.position);
            menu.setHeaderTitle(registro.getTitulo());
            getMenuInflater().inflate(R.menu.menu_contexto_registro, menu);
        }
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_excluir) {
            AdapterView.AdapterContextMenuInfo info =
                    (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
            if (info != null) {
                RegistroModel registro = adapter.getItem(info.position);
                confirmarExclusao(registro);
            }
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recarrega do SQLite sempre que a tela volta ao foco para refletir cadastros e edições.
        carregarRegistros();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        registroDAO.close();
    }

    private void confirmarExclusao(RegistroModel registro) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_titulo_excluir)
                .setMessage(getString(R.string.dialog_mensagem_excluir, registro.getTitulo()))
                .setPositiveButton(R.string.menu_excluir, (dialog, which) -> {
                    int linhas = registroDAO.excluir(registro.getId());
                    if (linhas > 0) {
                        carregarRegistros();
                        Toast.makeText(this, R.string.msg_registro_excluido, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, R.string.erro_excluir_registro, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.btn_cancelar, null)
                .show();
    }

    private void carregarRegistros() {
        List<RegistroModel> registros = registroDAO.listarTodos();
        adapter.atualizarLista(registros);
    }
}
