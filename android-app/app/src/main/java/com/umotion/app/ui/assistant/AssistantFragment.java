package com.umotion.app.ui.assistant;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.umotion.app.R;
import com.umotion.app.data.Resource;
import com.umotion.app.data.assistant.AssistantPrompts;
import com.umotion.app.data.assistant.ClassTrip;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.databinding.FragmentAssistantBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * FR-13 to FR-15 AI trip assistant. Owner: Member 5.
 * Type a question → see the recommended route with a short explanation, clearly labelled
 * when it comes from the AI. If the places aren't clear, pick them from two lists instead.
 * The question can also be spoken (Android's own speech recogniser, so no extra permission).
 */
public class AssistantFragment extends Fragment {

    private FragmentAssistantBinding binding;
    private AssistantViewModel viewModel;

    /** Places in the same order as the picker lists, to turn a selection back into an id. */
    private final List<Place> pickerPlaces = new ArrayList<>();
    @Nullable private String pickedFromId;
    @Nullable private String pickedToId;

    /** Voice input: the system speech screen returns what was said; we put it in the box and ask. */
    private final ActivityResultLauncher<Intent> voiceLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (binding == null || result.getResultCode() != Activity.RESULT_OK
                        || result.getData() == null) {
                    return;
                }
                ArrayList<String> said = result.getData()
                        .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (said != null && !said.isEmpty()) {
                    binding.etQuestion.setText(said.get(0));
                    ask();
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAssistantBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AssistantViewModel.class);

        binding.btnAsk.setOnClickListener(v -> ask());
        binding.tilQuestion.setEndIconOnClickListener(v -> startVoice());
        binding.etQuestion.setOnEditorActionListener((v, actionId, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEND || enter) {
                ask();
                return true;
            }
            return false;
        });
        for (Chip chip : new Chip[] {binding.chipExample1, binding.chipExample2, binding.chipExample3}) {
            chip.setOnClickListener(v -> {
                binding.etQuestion.setText(chip.getText());
                ask();
            });
        }

        binding.ddFrom.setOnItemClickListener((parent, v, position, id) ->
                pickedFromId = pickerPlaces.get(position).id);
        binding.ddTo.setOnItemClickListener((parent, v, position, id) ->
                pickedToId = pickerPlaces.get(position).id);
        binding.btnFindRoute.setOnClickListener(v -> {
            if (pickedFromId == null || pickedToId == null) {
                Snackbar.make(view, R.string.assistant_pick_both, Snackbar.LENGTH_SHORT).show();
                return;
            }
            viewModel.askWithPlaces(pickedFromId, pickedToId);
        });

        viewModel.getPlaces().observe(getViewLifecycleOwner(), this::showPlacesInPicker);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.status == Resource.Status.LOADING;
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnAsk.setEnabled(!loading);
            binding.btnFindRoute.setEnabled(!loading);
            if (loading) {
                binding.cardResult.setVisibility(View.GONE);
            } else if (state.status == Resource.Status.SUCCESS && state.data != null) {
                show(state.data);
            } else if (state.status == Resource.Status.ERROR) {
                Snackbar.make(view, state.message == null
                        ? getString(R.string.error_generic, "") : state.message,
                        Snackbar.LENGTH_LONG).show();
            }
        });
        viewModel.loadPlaces();
    }

    private void ask() {
        hideKeyboard();
        CharSequence text = binding.etQuestion.getText();
        viewModel.ask(text == null ? "" : text.toString());
    }

    private void startVoice() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                // Malaysian English; the recogniser still copes with Malay words.
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-MY")
                .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.assistant_voice_prompt));
        try {
            voiceLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Snackbar.make(binding.getRoot(), R.string.assistant_voice_unavailable,
                    Snackbar.LENGTH_LONG).show();
        }
    }

    private void show(AssistantResult result) {
        switch (result.kind) {
            case ROUTE:
                showRoute(result);
                break;
            case NO_CLASS:
                binding.cardResult.setVisibility(View.GONE);
                showPicker(getString(R.string.assistant_no_class), result);
                break;
            case ONLINE_CLASS:
                binding.cardResult.setVisibility(View.GONE);
                showPicker(getString(R.string.assistant_online_class,
                        AssistantViewModel.courseOf(result.nextClass),
                        AssistantViewModel.CLOCK.format(result.classStart)), result);
                break;
            case NO_ROUTE:
                binding.cardResult.setVisibility(View.GONE);
                showPicker(getString(R.string.assistant_no_route, result.fromName, result.toName), result);
                break;
            case ALL_REPORTED:
                binding.cardResult.setVisibility(View.GONE);
                showPicker(getString(R.string.assistant_all_reported, result.fromName, result.toName), result);
                break;
            case TOO_LONG:
                binding.cardResult.setVisibility(View.GONE);
                showPicker(getString(R.string.assistant_too_long, result.fromName, result.toName,
                        result.query.maxMinutes), result);
                break;
            case NEED_PLACES:
            default:
                binding.cardResult.setVisibility(View.GONE);
                showPicker(getString(R.string.assistant_need_places), result);
                break;
        }
    }

    private void showRoute(AssistantResult result) {
        Route route = result.route;
        if (route == null) return;
        binding.cardPicker.setVisibility(View.GONE);
        binding.cardResult.setVisibility(View.VISIBLE);

        binding.tvSource.setText(sourceLabel(result));
        binding.tvRouteTitle.setText(getString(R.string.assistant_route_title,
                result.fromName, result.toName));
        String label = AssistantPrompts.labelText(route.label);
        binding.tvRouteStats.setText(String.format(Locale.getDefault(),
                getString(R.string.assistant_route_stats),
                Character.toUpperCase(label.charAt(0)) + label.substring(1),
                route.minutes, route.distanceKm, route.coveredPercent,
                getString(route.hasStairs ? R.string.assistant_stairs : R.string.assistant_no_stairs)));
        binding.tvExplanation.setText(result.explanation);
        showLeaveBy(result);
        showStartNote(result);

        if (route.steps == null || route.steps.isEmpty()) {
            binding.tvSteps.setText(R.string.assistant_no_steps);
        } else {
            StringBuilder steps = new StringBuilder();
            for (int i = 0; i < route.steps.size(); i++) {
                if (i > 0) steps.append('\n');
                steps.append(i + 1).append(". ").append(route.steps.get(i));
            }
            binding.tvSteps.setText(steps);
        }
        binding.tvResponseTime.setText(getString(R.string.assistant_response_time,
                result.responseMs / 1000.0));
    }

    /** "Leave by 1:42 PM / for WIA2007 at 2:00 PM", only for next-class questions. */
    private void showLeaveBy(AssistantResult result) {
        if (result.leaveBy == null || result.classStart == null) {
            binding.groupLeave.setVisibility(View.GONE);
            return;
        }
        binding.groupLeave.setVisibility(View.VISIBLE);
        binding.tvLeaveBy.setText(result.late
                ? getString(R.string.assistant_leave_now)
                : getString(R.string.assistant_leave_by, AssistantViewModel.CLOCK.format(result.leaveBy)));
        String course = result.nextClass != null && result.nextClass.courseCode != null
                ? result.nextClass.courseCode : "";
        binding.tvLeaveFor.setText(getString(R.string.assistant_leave_for, course,
                AssistantViewModel.CLOCK.format(result.classStart)));
    }

    /** Tells the student where we assumed they start, when they didn't say. */
    private void showStartNote(AssistantResult result) {
        if (result.startReason == null) {
            binding.tvStartNote.setVisibility(View.GONE);
            return;
        }
        binding.tvStartNote.setVisibility(View.VISIBLE);
        binding.tvStartNote.setText(result.startReason == ClassTrip.StartReason.CURRENT_CLASS
                ? getString(R.string.assistant_start_class,
                        result.startCourse != null ? result.startCourse : "", result.fromName)
                : getString(R.string.assistant_start_college, result.fromName));
    }

    /** FR-15: every answer says where it came from. */
    private String sourceLabel(AssistantResult result) {
        if (result.understoodByAi && result.explainedByAi) {
            return getString(R.string.assistant_label_ai);
        }
        if (result.understoodByAi) {
            return getString(R.string.assistant_label_ai_template);
        }
        return getString(result.pickedByHand
                ? R.string.assistant_label_manual : R.string.assistant_label_fallback);
    }

    private void showPicker(String message, AssistantResult result) {
        binding.cardPicker.setVisibility(View.VISIBLE);
        binding.tvPickerMessage.setText(message);
        // Pre-fill whatever we did understand.
        preselect(binding.ddFrom, result.query.fromPlaceId, true);
        preselect(binding.ddTo, result.query.toPlaceId, false);
    }

    private void showPlacesInPicker(List<Place> places) {
        pickerPlaces.clear();
        if (places != null) pickerPlaces.addAll(places);
        List<String> names = new ArrayList<>();
        for (Place place : pickerPlaces) names.add(place.name != null ? place.name : place.id);
        binding.ddFrom.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, names));
        binding.ddTo.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, names));
    }

    private void preselect(com.google.android.material.textfield.MaterialAutoCompleteTextView dropdown,
                           @Nullable String placeId, boolean isFrom) {
        if (placeId == null) return;
        for (Place place : pickerPlaces) {
            if (placeId.equals(place.id)) {
                dropdown.setText(place.name != null ? place.name : place.id, false);
                if (isFrom) pickedFromId = placeId; else pickedToId = placeId;
                return;
            }
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = requireContext().getSystemService(InputMethodManager.class);
        if (imm != null) imm.hideSoftInputFromWindow(binding.etQuestion.getWindowToken(), 0);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
