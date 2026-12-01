package com.atlas.app.ui;

import android.app.Application;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.atlas.app.AtlasApp;
import com.atlas.app.data.ActivityRecord;
import com.atlas.app.data.CaptureZone;
import com.atlas.app.data.GameRepository;
import com.atlas.app.data.Mission;
import com.atlas.app.data.Profile;
import com.atlas.app.sensors.LocationTracker;
import com.atlas.app.tracking.TrackingManager;
import com.atlas.app.tracking.TrackingService;
import com.atlas.app.tracking.TrackingState;

import java.util.List;

/**
 * ViewModel utama: menyatukan database, service pelacakan, sensor lokasi,
 * dan AI coach dalam satu state yang dipakai semua layar.
 */
public class GameViewModel extends AndroidViewModel {

    private final GameRepository repository;
    private final LocationTracker locationTracker;

    private final MutableLiveData<double[]> currentLocation = new MutableLiveData<>();
    private final MutableLiveData<String> recommendation = new MutableLiveData<>();
    private final MutableLiveData<Boolean> thinking = new MutableLiveData<>(Boolean.FALSE);

    public GameViewModel(@NonNull Application application) {
        super(application);
        AtlasApp app = (AtlasApp) application;
        repository = app.getRepository();
        locationTracker = new LocationTracker(application);

        repository.ensureProfile();
        repository.ensureMissions();
        startLocation();
    }

    public LiveData<Profile> profile() {
        return repository.profile();
    }

    public LiveData<List<ActivityRecord>> activities() {
        return repository.activities();
    }

    public LiveData<List<Mission>> missions() {
        return repository.missions();
    }

    public LiveData<List<CaptureZone>> zones() {
        return repository.zones();
    }

    public LiveData<TrackingState> tracking() {
        return TrackingManager.state();
    }

    public LiveData<double[]> currentLocation() {
        return currentLocation;
    }

    public LiveData<String> recommendation() {
        return recommendation;
    }

    public LiveData<Boolean> thinking() {
        return thinking;
    }

    public GameRepository repository() {
        return repository;
    }

    /** Mulai (atau mulai ulang) aliran lokasi setelah izin diberikan. */
    public void startLocation() {
        locationTracker.start(this::onLocation);
    }

    private void onLocation(Location location) {
        final double lat = location.getLatitude();
        final double lng = location.getLongitude();

        currentLocation.setValue(new double[]{lat, lng});
        repository.ensureZones(lat, lng);
        repository.captureZoneAt(lat, lng, zone -> {
            if (zone != null) {
                TrackingManager.notifyMessage(
                        "Zona direbut: " + zone.name + " • +" + zone.rewardXp + " XP");
            }
        });
    }

    public void startTracking(String type) {
        TrackingService.start(getApplication(), type);
    }

    public void stopTracking() {
        TrackingService.stop(getApplication());
    }

    public void claimMission(long missionId) {
        repository.claimMission(missionId);
    }

    public void askRecommendation() {
        if (Boolean.TRUE.equals(thinking.getValue())) {
            return;
        }
        thinking.setValue(Boolean.TRUE);
        ((AtlasApp) getApplication()).getCoach().dailyRecommendation(text -> {
            recommendation.setValue(text);
            thinking.setValue(Boolean.FALSE);
        });
    }

    public void clearMessage() {
        TrackingManager.clearMessage();
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        locationTracker.stop();
    }
}
