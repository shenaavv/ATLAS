package com.atlas.app;

import android.app.Application;

import com.atlas.app.ai.AiCoach;
import com.atlas.app.ai.GeminiClient;
import com.atlas.app.data.AppDatabase;
import com.atlas.app.data.GameRepository;
import com.atlas.app.sensors.SensorHub;
import com.atlas.app.tracking.Notifications;

/** Container sederhana: database, repository, klien AI, dan sensor. */
public class AtlasApp extends Application {

    private AppDatabase database;
    private GameRepository repository;
    private GeminiClient gemini;
    private AiCoach coach;
    private SensorHub sensors;

    @Override
    public void onCreate() {
        super.onCreate();
        Notifications.createChannels(this);
    }

    public AppDatabase getDatabase() {
        if (database == null) {
            database = AppDatabase.get(this);
        }
        return database;
    }

    public GameRepository getRepository() {
        if (repository == null) {
            repository = new GameRepository(getDatabase().gameDao());
        }
        return repository;
    }

    public GeminiClient getGemini() {
        if (gemini == null) {
            gemini = new GeminiClient();
        }
        return gemini;
    }

    public AiCoach getCoach() {
        if (coach == null) {
            coach = new AiCoach(getRepository(), getGemini());
        }
        return coach;
    }

    public SensorHub getSensors() {
        if (sensors == null) {
            sensors = new SensorHub(this);
        }
        return sensors;
    }
}
