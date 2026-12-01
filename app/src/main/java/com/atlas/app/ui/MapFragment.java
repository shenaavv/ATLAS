package com.atlas.app.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.atlas.app.MainActivity;
import com.atlas.app.R;
import com.atlas.app.data.CaptureZone;
import com.atlas.app.tracking.TrackingState;
import com.atlas.app.util.Fmt;
import com.atlas.app.util.Geo;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Peta: posisi live, zona rebutan, rute sesi, dan kontrol mulai/akhiri. */
public class MapFragment extends Fragment {

    private static final int ACCENT = 0xFF12D6A0;
    private static final int AMBER = 0xFFFFB020;

    private GameViewModel viewModel;
    private GoogleMap map;
    private String sport = "RUN";
    private boolean cameraCentered = false;

    private Polyline polyline;
    private final List<Marker> zoneMarkers = new ArrayList<>();
    private final List<Circle> zoneCircles = new ArrayList<>();

    private MaterialButton btnRun;
    private MaterialButton btnWalk;
    private MaterialButton btnCycle;
    private MaterialButton btnStart;
    private MaterialButton btnStop;
    private TextView tvLabel;
    private TextView tvDistance;
    private TextView tvTime;
    private TextView tvPace;
    private TextView tvSteps;
    private TextView tvSensorLine;
    private TextView tvPermission;
    private LinearLayout zoneContainer;

    public MapFragment() {
        super(R.layout.fragment_map);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        btnRun = view.findViewById(R.id.btn_run);
        btnWalk = view.findViewById(R.id.btn_walk);
        btnCycle = view.findViewById(R.id.btn_cycle);
        btnStart = view.findViewById(R.id.btn_start_track);
        btnStop = view.findViewById(R.id.btn_stop_track);
        tvLabel = view.findViewById(R.id.tv_session_label);
        tvDistance = view.findViewById(R.id.tv_map_distance);
        tvTime = view.findViewById(R.id.tv_map_time);
        tvPace = view.findViewById(R.id.tv_map_pace);
        tvSteps = view.findViewById(R.id.tv_map_steps);
        tvSensorLine = view.findViewById(R.id.tv_sensor_line);
        tvPermission = view.findViewById(R.id.tv_permission);
        zoneContainer = view.findViewById(R.id.ll_zones);
        MaterialButton permissionButton = view.findViewById(R.id.btn_permission);

        SupportMapFragment mapFragment;
        Fragment existing = getChildFragmentManager().findFragmentById(R.id.map_container);
        if (existing instanceof SupportMapFragment) {
            mapFragment = (SupportMapFragment) existing;
        } else {
            mapFragment = SupportMapFragment.newInstance();
            getChildFragmentManager().beginTransaction()
                    .replace(R.id.map_container, mapFragment)
                    .commit();
        }
        mapFragment.getMapAsync(this::onMapReady);

        selectSport("RUN");

        btnRun.setOnClickListener(v -> selectSport("RUN"));
        btnWalk.setOnClickListener(v -> selectSport("WALK"));
        btnCycle.setOnClickListener(v -> selectSport("CYCLE"));

        btnStart.setOnClickListener(v -> {
            MainActivity activity = (MainActivity) requireActivity();
            if (!activity.hasLocationPermission()) {
                activity.requestPermissionsAgain();
                Toast.makeText(requireContext(), "Beri izin lokasi dulu", Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.startTracking(sport);
        });
        btnStop.setOnClickListener(v -> viewModel.stopTracking());

        if (permissionButton != null) {
            permissionButton.setOnClickListener(v ->
                    ((MainActivity) requireActivity()).requestPermissionsAgain());
        }

        viewModel.tracking().observe(getViewLifecycleOwner(), this::renderTracking);
        viewModel.zones().observe(getViewLifecycleOwner(), this::renderZones);
        viewModel.currentLocation().observe(getViewLifecycleOwner(), this::onLocationChanged);
    }

    // ------------------------------------------------------------------
    // Peta
    // ------------------------------------------------------------------

    private void onMapReady(GoogleMap googleMap) {
        map = googleMap;
        map.getUiSettings().setZoomControlsEnabled(false);
        map.getUiSettings().setMapToolbarEnabled(false);
        map.setMapType(GoogleMap.MAP_TYPE_NORMAL);
        enableMyLocation();

        renderZones(viewModel.zones().getValue());
        TrackingState state = viewModel.tracking().getValue();
        if (state != null) {
            drawRoute(state.points);
        }
    }

    private void enableMyLocation() {
        if (map == null || !isAdded()) {
            return;
        }
        boolean granted =
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED
                        || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;
        if (!granted) {
            return;
        }
        try {
            map.setMyLocationEnabled(true);
        } catch (SecurityException ignored) {
            // Izin dicabut di tengah jalan.
        }
    }

    private void onLocationChanged(double[] location) {
        if (location == null) {
            return;
        }
        renderZoneList(viewModel.zones().getValue(), location);
        if (map != null && !cameraCentered) {
            LatLng target = new LatLng(location[0], location[1]);
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 17f));
            cameraCentered = true;
        }
    }

    private void renderZones(List<CaptureZone> zones) {
        if (map == null || zones == null) {
            return;
        }
        for (Marker marker : zoneMarkers) {
            marker.remove();
        }
        zoneMarkers.clear();
        for (Circle circle : zoneCircles) {
            circle.remove();
        }
        zoneCircles.clear();

        for (CaptureZone zone : zones) {
            LatLng center = new LatLng(zone.lat, zone.lng);
            zoneCircles.add(map.addCircle(new CircleOptions()
                    .center(center)
                    .radius(zone.radiusM)
                    .fillColor(zone.captured ? 0x2E12D6A0 : 0x2EFFB020)
                    .strokeColor(zone.captured ? ACCENT : AMBER)
                    .strokeWidth(3f)));

            zoneMarkers.add(map.addMarker(new MarkerOptions()
                    .position(center)
                    .title(zone.name)
                    .snippet(zone.captured
                            ? "Sudah direbut"
                            : "+" + zone.rewardXp + " XP • +" + zone.rewardCoins + " koin")
                    .icon(BitmapDescriptorFactory.defaultMarker(zone.captured
                            ? BitmapDescriptorFactory.HUE_GREEN
                            : BitmapDescriptorFactory.HUE_ORANGE))));
        }
        renderZoneList(zones, viewModel.currentLocation().getValue());
    }

    private void renderZoneList(List<CaptureZone> zones, double[] here) {
        if (zoneContainer == null || !isAdded()) {
            return;
        }
        zoneContainer.removeAllViews();
        if (zones == null || zones.isEmpty()) {
            return;
        }

        List<CaptureZone> active = new ArrayList<>();
        for (CaptureZone zone : zones) {
            if (!zone.captured) {
                active.add(zone);
            }
        }
        if (active.isEmpty()) {
            TextView tv = buildRow("Semua zona di sekitarmu sudah dikuasai.");
            zoneContainer.addView(tv);
            return;
        }

        if (here != null) {
            Collections.sort(active, (a, b) -> Double.compare(
                    Geo.distanceMeters(here[0], here[1], a.lat, a.lng),
                    Geo.distanceMeters(here[0], here[1], b.lat, b.lng)));
        }

        int shown = 0;
        for (CaptureZone zone : active) {
            if (shown >= 4) {
                break;
            }
            String distance = here == null
                    ? "-"
                    : Fmt.distance(Geo.distanceMeters(here[0], here[1], zone.lat, zone.lng));
            zoneContainer.addView(buildRow(zone.name + "  •  " + distance));
            shown++;
        }
    }

    private TextView buildRow(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.atlas_text));
        tv.setTextSize(12f);
        tv.setPadding(0, 6, 0, 0);
        return tv;
    }

    // ------------------------------------------------------------------
    // Sesi
    // ------------------------------------------------------------------

    private void renderTracking(TrackingState state) {
        if (state == null || !isAdded()) {
            return;
        }
        boolean active = state.active;

        btnStart.setVisibility(active ? View.GONE : View.VISIBLE);
        btnStop.setVisibility(active ? View.VISIBLE : View.GONE);
        btnRun.setEnabled(!active);
        btnWalk.setEnabled(!active);
        btnCycle.setEnabled(!active);

        tvLabel.setText(active ? "SESI " + state.type : "PILIH AKTIVITAS");
        tvDistance.setText(Fmt.distance(state.distanceM));
        tvTime.setText(Fmt.duration(state.durationSec));
        tvPace.setText(Fmt.pace(state.paceSecPerKm()));
        tvSteps.setText(String.valueOf(state.steps));
        tvSensorLine.setText("Sensor: guncangan " + state.shakeCount
                + " • cahaya " + (int) state.lightLux + " lux");

        drawRoute(state.points);

        if (state.message != null) {
            Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show();
            viewModel.clearMessage();
        }
    }

    private void drawRoute(List<double[]> points) {
        if (map == null || points == null) {
            return;
        }
        List<LatLng> path = new ArrayList<>();
        for (double[] point : points) {
            path.add(new LatLng(point[0], point[1]));
        }
        if (path.size() < 2) {
            return;
        }
        if (polyline == null) {
            polyline = map.addPolyline(new PolylineOptions().width(10f).color(ACCENT));
        }
        polyline.setPoints(path);
    }

    private void selectSport(String type) {
        sport = type;
        styleSport(btnRun, "RUN".equals(type));
        styleSport(btnWalk, "WALK".equals(type));
        styleSport(btnCycle, "CYCLE".equals(type));
    }

    private void styleSport(MaterialButton button, boolean selected) {
        if (button == null || !isAdded()) {
            return;
        }
        int background = ContextCompat.getColor(requireContext(),
                selected ? R.color.atlas_accent : R.color.atlas_surface3);
        int text = ContextCompat.getColor(requireContext(),
                selected ? R.color.atlas_bg : R.color.atlas_text);
        button.setBackgroundTintList(ColorStateList.valueOf(background));
        button.setTextColor(text);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (tvPermission != null && isAdded()) {
            boolean granted = ((MainActivity) requireActivity()).hasLocationPermission();
            tvPermission.setVisibility(granted ? View.GONE : View.VISIBLE);
        }
        enableMyLocation();
    }
}
