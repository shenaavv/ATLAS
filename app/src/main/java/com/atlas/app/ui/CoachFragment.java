package com.atlas.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.atlas.app.R;
import com.atlas.app.ui.adapter.ChatAdapter;
import com.google.android.material.button.MaterialButton;

/** Chat dengan AI Coach (Google Gemini). */
public class CoachFragment extends Fragment {

    private CoachViewModel viewModel;
    private ChatAdapter adapter;
    private RecyclerView recyclerView;
    private EditText input;

    public CoachFragment() {
        super(R.layout.fragment_coach);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CoachViewModel.class);

        recyclerView = view.findViewById(R.id.rv_chat);
        input = view.findViewById(R.id.et_message);
        MaterialButton sendButton = view.findViewById(R.id.btn_send);
        TextView status = view.findViewById(R.id.tv_coach_status);

        if (!viewModel.isAiReady()) {
            status.setVisibility(View.VISIBLE);
            status.setText("GEMINI_API_KEY belum diisi — jawaban memakai mode offline.");
        }

        adapter = new ChatAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        viewModel.messages().observe(getViewLifecycleOwner(), messages -> {
            adapter.submit(messages);
            if (messages != null && !messages.isEmpty()) {
                recyclerView.scrollToPosition(messages.size() - 1);
            }
        });

        viewModel.busy().observe(getViewLifecycleOwner(),
                busy -> sendButton.setEnabled(!Boolean.TRUE.equals(busy)));

        sendButton.setOnClickListener(v -> {
            String text = input.getText().toString();
            input.setText("");
            viewModel.send(text);
        });

        view.findViewById(R.id.chip_plan).setOnClickListener(v ->
                viewModel.send("Buat rencana latihan hari ini"));
        view.findViewById(R.id.chip_zone).setOnClickListener(v ->
                viewModel.send("Zona mana yang sebaiknya saya rebut dulu?"));
        view.findViewById(R.id.chip_pace).setOnClickListener(v ->
                viewModel.send("Tips memperbaiki pace lari saya"));
    }
}
