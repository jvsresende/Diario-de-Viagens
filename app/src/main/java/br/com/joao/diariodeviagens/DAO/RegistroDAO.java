package br.com.joao.diariodeviagens.DAO;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

import br.com.joao.diariodeviagens.Model.RegistroModel;

// Responsável por criar o banco SQLite e executar as operações CRUD da tabela registros.
public class RegistroDAO extends SQLiteOpenHelper {

    private static final String NOME_BANCO = "diario_viagens.db";
    private static final int VERSAO_BANCO = 1;

    private static final String TABELA = "registros";
    private static final String COL_ID = "id";
    private static final String COL_TITULO = "titulo";
    private static final String COL_LOCAL = "local";
    private static final String COL_DATA = "data";
    private static final String COL_OBSERVACOES = "observacoes";
    private static final String COL_CAMINHO_FOTO = "caminho_foto";
    private static final String COL_LATITUDE = "latitude";
    private static final String COL_LONGITUDE = "longitude";
    private static final String COL_CAMINHO_AUDIO = "caminho_audio";
    private static final String COL_AVALIACAO = "avaliacao";

    public RegistroDAO(Context context) {
        super(context, NOME_BANCO, null, VERSAO_BANCO);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABELA + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITULO + " TEXT NOT NULL, "
                + COL_LOCAL + " TEXT NOT NULL, "
                + COL_DATA + " TEXT NOT NULL, "
                + COL_OBSERVACOES + " TEXT, "
                + COL_CAMINHO_FOTO + " TEXT, "
                + COL_LATITUDE + " REAL, "
                + COL_LONGITUDE + " REAL, "
                + COL_CAMINHO_AUDIO + " TEXT, "
                + COL_AVALIACAO + " INTEGER DEFAULT 0"
                + ");";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABELA);
        onCreate(db);
    }

    public long inserir(RegistroModel registro) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues valores = montarContentValues(registro);
        long idGerado = db.insert(TABELA, null, valores);
        if (idGerado != -1) {
            registro.setId(idGerado);
        }
        return idGerado;
    }

    public int atualizar(RegistroModel registro) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues valores = montarContentValues(registro);
        return db.update(
                TABELA,
                valores,
                COL_ID + " = ?",
                new String[]{String.valueOf(registro.getId())}
        );
    }

    public int excluir(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                TABELA,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public RegistroModel buscarPorId(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABELA,
                null,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                return cursorParaRegistro(cursor);
            }
            return null;
        }
    }

    public List<RegistroModel> listarTodos() {
        List<RegistroModel> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        // Ordena do registro mais recente para o mais antigo.
        try (Cursor cursor = db.query(
                TABELA,
                null,
                null,
                null,
                null,
                null,
                COL_ID + " DESC"
        )) {
            while (cursor.moveToNext()) {
                lista.add(cursorParaRegistro(cursor));
            }
        }
        return lista;
    }

    public List<RegistroModel> listarComCoordenadas() {
        List<RegistroModel> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String where = COL_LATITUDE + " IS NOT NULL AND " + COL_LONGITUDE + " IS NOT NULL";
        try (Cursor cursor = db.query(
                TABELA,
                null,
                where,
                null,
                null,
                null,
                COL_ID + " DESC"
        )) {
            while (cursor.moveToNext()) {
                lista.add(cursorParaRegistro(cursor));
            }
        }
        return lista;
    }

    private ContentValues montarContentValues(RegistroModel registro) {
        ContentValues valores = new ContentValues();
        valores.put(COL_TITULO, registro.getTitulo());
        valores.put(COL_LOCAL, registro.getLocal());
        valores.put(COL_DATA, registro.getData());
        valores.put(COL_OBSERVACOES, registro.getObservacoes());
        valores.put(COL_CAMINHO_FOTO, registro.getCaminhoFoto());

        // Salva NULL quando não há GPS para evitar gravar coordenadas 0.0 por engano.
        if (registro.getLatitude() != null) {
            valores.put(COL_LATITUDE, registro.getLatitude());
        } else {
            valores.putNull(COL_LATITUDE);
        }

        if (registro.getLongitude() != null) {
            valores.put(COL_LONGITUDE, registro.getLongitude());
        } else {
            valores.putNull(COL_LONGITUDE);
        }

        valores.put(COL_CAMINHO_AUDIO, registro.getCaminhoAudio());
        valores.put(COL_AVALIACAO, registro.getAvaliacao());
        return valores;
    }

    private RegistroModel cursorParaRegistro(Cursor cursor) {
        RegistroModel registro = new RegistroModel();
        registro.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)));
        registro.setTitulo(cursor.getString(cursor.getColumnIndexOrThrow(COL_TITULO)));
        registro.setLocal(cursor.getString(cursor.getColumnIndexOrThrow(COL_LOCAL)));
        registro.setData(cursor.getString(cursor.getColumnIndexOrThrow(COL_DATA)));
        registro.setObservacoes(cursor.getString(cursor.getColumnIndexOrThrow(COL_OBSERVACOES)));
        registro.setCaminhoFoto(cursor.getString(cursor.getColumnIndexOrThrow(COL_CAMINHO_FOTO)));

        int idxLat = cursor.getColumnIndexOrThrow(COL_LATITUDE);
        if (!cursor.isNull(idxLat)) {
            registro.setLatitude(cursor.getDouble(idxLat));
        }

        int idxLon = cursor.getColumnIndexOrThrow(COL_LONGITUDE);
        if (!cursor.isNull(idxLon)) {
            registro.setLongitude(cursor.getDouble(idxLon));
        }

        registro.setCaminhoAudio(cursor.getString(cursor.getColumnIndexOrThrow(COL_CAMINHO_AUDIO)));
        registro.setAvaliacao(cursor.getInt(cursor.getColumnIndexOrThrow(COL_AVALIACAO)));
        return registro;
    }
}
