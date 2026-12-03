package br.com.joao.diariodeviagens;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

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
    private RegistroDAO registroDAO;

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
        mapView.getOverlays().clear();

        List<RegistroModel> registrosComGps = registroDAO.listarComCoordenadas();
        List<GeoPoint> pontos = new ArrayList<>();

        for (RegistroModel registro : registrosComGps) {
            GeoPoint ponto = new GeoPoint(registro.getLatitude(), registro.getLongitude());
            pontos.add(ponto);

            Marker marcador = new Marker(mapView);
            marcador.setPosition(ponto);
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcador.setTitle(registro.getTitulo());
            marcador.setSnippet(getString(R.string.marcador_data_local, registro.getData(), registro.getLocal()));
            mapView.getOverlays().add(marcador);
        }

        if (pontos.size() == 1) {
            IMapController controller = mapView.getController();
            controller.setZoom(ZOOM_MARCADOR_UNICO);
            controller.setCenter(pontos.get(0));
        } else if (pontos.size() > 1) {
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
}
