package com.atlas.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.atlas.app.AtlasApp;
import com.atlas.app.ai.AiCoach;

import java.util.ArrayList;
import java.util.List;

/** ViewModel khusus layar AI Coach. */
public class CoachViewModel extends AndroidViewModel {

    public static class Message {
        public final boolean fromUser;
        public final String text;
        public final boolean pending;

        public Message(boolean fromUser, String text) {
            this(fromUser, text, false);
        }

        public Message(boolean fromUser, String text, boolean pending) {
            this.fromUser = fromUser;
            this.text = text;
            this.pending = pending;
        }
    }

    private final AiCoach coach;
    private final MutableLiveData<List<Message>> messages = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(Boolean.FALSE);

    public CoachViewModel(@NonNull Application application) {
        super(application);
        coach = ((AtlasApp) application).getCoach();

        List<Message> initial = new ArrayList<>();
        initial.add(new Message(false,
                "Halo! Aku Coach, asisten AI ATLAS. Tanya apa saja soal latihan, target jarak, "
                        + "misi, atau zona yang perlu direbut. Aku bisa lihat statistik kamu."));
        messages.setValue(initial);
    }

    public LiveData<List<Message>> messages() {
        return messages;
    }

    public LiveData<Boolean> busy() {
        return busy;
    }

    public boolean isAiReady() {
        return coach.isReady();
    }

    public void send(String text) {
        final String question = text == null ? "" : text.trim();
        if (question.isEmpty() || Boolean.TRUE.equals(busy.getValue())) {
            return;
        }

        List<Message> withQuestion = new ArrayList<>(current());
        withQuestion.add(new Message(true, question));
        withQuestion.add(new Message(false, "Coach sedang berpikir…", true));
        messages.setValue(withQuestion);
        busy.setValue(Boolean.TRUE);

        coach.ask(question, answer -> {
            List<Message> updated = new ArrayList<>();
            for (Message m : current()) {
                if (!m.pending) {
                    updated.add(m);
                }
            }
            updated.add(new Message(false, answer));
            messages.setValue(updated);
            busy.setValue(Boolean.FALSE);
        });
    }

    public void reset() {
        coach.resetConversation();
        List<Message> initial = new ArrayList<>();
        initial.add(new Message(false, "Percakapan baru. Ada yang mau ditanyakan?"));
        messages.setValue(initial);
    }

    private List<Message> current() {
        List<Message> list = messages.getValue();
        return list == null ? new ArrayList<>() : list;
    }
}
