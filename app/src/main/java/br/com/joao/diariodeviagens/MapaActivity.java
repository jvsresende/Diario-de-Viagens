package br.com.joao.diariodeviagens;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.infowindow.InfoWindow;

import java.util.ArrayList;
import java.util.List;

import br.com.joao.diariodeviagens.DAO.RegistroDAO;
import br.com.joao.diariodeviagens.Model.RegistroModel;

public class MapaActivity extends AppCompatActivity {

    private static final double LATITUDE_PADRAO = -20.7192;
    private static final double LONGITUDE_PADRAO = -46.6097;
    private static final double ZOOM_PADRAO = 5.0;
    private static final double ZOOM_MARCADOR_UNICO = 14.0;

    private MapView mapView;
    private MaterialCardView cardAvisoMapa;
    private TextView txtAvisoMapa;
    private RegistroDAO registroDAO;
    private boolean avisoToastJaExibido;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Deve ser configurado antes do setContentView para o OpenStreetMap aceitar o download dos mapas.
        Configuration.getInstance().load(
                getApplicationContext(),
                getSharedPreferences("osmdroid", MODE_PRIVATE)
        );
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_mapa);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.titulo_mapa);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        registroDAO = new RegistroDAO(this);

        mapView = findViewById(R.id.mapView);
        cardAvisoMapa = findViewById(R.id.cardAvisoMapa);
        txtAvisoMapa = findViewById(R.id.txtAvisoMapa);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);

        IMapController controller = mapView.getController();
        controller.setZoom(ZOOM_PADRAO);
        controller.setCenter(new GeoPoint(LATITUDE_PADRAO, LONGITUDE_PADRAO));
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
        carregarMarcadores();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        registroDAO.close();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void carregarMarcadores() {
        InfoWindow.closeAllInfoWindowsOn(mapView);
        mapView.getOverlays().clear();

        List<RegistroModel> todosRegistros = registroDAO.listarTodos();
        List<GeoPoint> pontos = new ArrayList<>();
        int semCoordenadas = 0;

        for (RegistroModel registro : todosRegistros) {
            if (!coordenadasValidas(registro)) {
                semCoordenadas++;
                continue;
            }

            GeoPoint ponto = new GeoPoint(registro.getLatitude(), registro.getLongitude());
            pontos.add(ponto);

            Marker marcador = new Marker(mapView);
            marcador.setPosition(ponto);
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcador.setTitle(registro.getTitulo());
            marcador.setSnippet(getString(R.string.marcador_data_local, registro.getData(), registro.getLocal()));
            marcador.setRelatedObject(registro);
            marcador.setInfoWindow(new JanelaMarcador(mapView));
            marcador.setOnMarkerClickListener((marker, map) -> {
                InfoWindow.closeAllInfoWindowsOn(map);
                marker.showInfoWindow();
                map.getController().animateTo(marker.getPosition());
                return true;
            });

            mapView.getOverlays().add(marcador);
        }

        atualizarAvisoMapa(todosRegistros.size(), pontos.size(), semCoordenadas);

        if (pontos.isEmpty()) {
            IMapController controller = mapView.getController();
            controller.setZoom(ZOOM_PADRAO);
            controller.setCenter(new GeoPoint(LATITUDE_PADRAO, LONGITUDE_PADRAO));
        } else if (pontos.size() == 1) {
            IMapController controller = mapView.getController();
            controller.setZoom(ZOOM_MARCADOR_UNICO);
            controller.setCenter(pontos.get(0));
        } else {
            BoundingBox caixa = BoundingBox.fromGeoPoints(pontos);
            if (caixa.getLatitudeSpan() == 0 && caixa.getLongitudeSpan() == 0) {
                IMapController controller = mapView.getController();
                controller.setZoom(ZOOM_MARCADOR_UNICO);
                controller.setCenter(pontos.get(0));
            } else {
                // Usa post() para enquadrar todos os marcadores somente após o MapView ter tamanho na tela.
                mapView.post(() -> mapView.zoomToBoundingBox(caixa, true, 100));
            }
        }

        mapView.invalidate();
    }

    private boolean coordenadasValidas(RegistroModel registro) {
        if (!registro.temCoordenadas()) {
            return false;
        }
        double lat = registro.getLatitude();
        double lon = registro.getLongitude();
        return !Double.isNaN(lat) && !Double.isNaN(lon)
                && lat >= -90.0 && lat <= 90.0
                && lon >= -180.0 && lon <= 180.0;
    }

    private void atualizarAvisoMapa(int totalRegistros, int comCoordenadas, int semCoordenadas) {
        if (totalRegistros == 0) {
            txtAvisoMapa.setText(R.string.aviso_mapa_sem_registros);
            cardAvisoMapa.setVisibility(View.VISIBLE);
            exibirToastAvisoUmaVez(R.string.aviso_mapa_sem_registros);
        } else if (comCoordenadas == 0) {
            txtAvisoMapa.setText(getString(R.string.aviso_mapa_nenhum_com_gps, totalRegistros));
            cardAvisoMapa.setVisibility(View.VISIBLE);
            exibirToastAvisoUmaVez(R.string.aviso_mapa_toast_sem_gps);
        } else if (semCoordenadas > 0) {
            txtAvisoMapa.setText(getString(R.string.aviso_mapa_parcial_gps, comCoordenadas, semCoordenadas));
            cardAvisoMapa.setVisibility(View.VISIBLE);
        } else {
            cardAvisoMapa.setVisibility(View.GONE);
        }
    }

    private void exibirToastAvisoUmaVez(int mensagemResId) {
        if (!avisoToastJaExibido) {
            avisoToastJaExibido = true;
            Toast.makeText(this, mensagemResId, Toast.LENGTH_LONG).show();
        }
    }

    private void abrirEdicaoRegistro(RegistroModel registro) {
        // Recarrega do banco pelo ID para garantir que a tela de edição abra com os dados mais recentes.
        RegistroModel atualizado = registroDAO.buscarPorId(registro.getId());
        if (atualizado == null) {
            Toast.makeText(this, R.string.erro_registro_nao_encontrado, Toast.LENGTH_SHORT).show();
            carregarMarcadores();
            return;
        }
        Intent intent = new Intent(this, RegistroActivity.class);
        intent.putExtra(RegistroActivity.EXTRA_REGISTRO, atualizado);
        startActivity(intent);
    }

    // Janela personalizada do marcador que exibe título/data e abre a edição ao toque.
    private class JanelaMarcador extends InfoWindow {

        JanelaMarcador(MapView mapView) {
            super(R.layout.janela_marcador, mapView);
        }

        @Override
        public void onOpen(Object item) {
            Marker marker = (Marker) item;
            Object relacionado = marker.getRelatedObject();
            if (!(relacionado instanceof RegistroModel)) {
                return;
            }

            RegistroModel registro = (RegistroModel) relacionado;
            TextView txtTitulo = mView.findViewById(R.id.txtJanelaTitulo);
            TextView txtData = mView.findViewById(R.id.txtJanelaData);

            txtTitulo.setText(registro.getTitulo());
            txtData.setText(getString(R.string.marcador_data_local, registro.getData(), registro.getLocal()));

            mView.setOnClickListener(v -> {
                close();
                abrirEdicaoRegistro(registro);
            });
        }

        @Override
        public void onClose() {
        }
    }
}
