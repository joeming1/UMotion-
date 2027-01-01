package com.umotion.app.ui.routes;

import android.content.Context;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.umotion.app.R;
import com.umotion.app.data.model.Place;

import java.util.Collections;
import java.util.List;

/**
 * FR-07: a searchable From or To box. Type a name or alias to get suggestions, or tap to scroll
 * through every place. Used by the Routes and Reports screens; their ViewModels keep the choice.
 */
public final class PlaceBox {

    private final TextInputLayout layout;
    private final MaterialAutoCompleteTextView box;
    private final PlaceOptionAdapter options;
    private final LiveData<Place> chosen;
    private final Consumer<Place> choose;
    private List<Place> places = Collections.emptyList();

    /**
     * @param layout holds a MaterialAutoCompleteTextView
     * @param owner  the fragment's view lifecycle
     * @param chosen the chosen place, shown in the box whenever it changes
     * @param choose called with the user's choice, or null when they empty the box
     */
    public PlaceBox(TextInputLayout layout, LifecycleOwner owner,
                    LiveData<Place> chosen, Consumer<Place> choose) {
        this.layout = layout;
        this.box = (MaterialAutoCompleteTextView) layout.getEditText();
        this.options = new PlaceOptionAdapter(layout.getContext());
        this.chosen = chosen;
        this.choose = choose;

        box.setAdapter(options);
        // Same width as the box, so long names wrap instead of running off the screen.
        box.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) {
                box.setDropDownWidth(right - left);
            }
        });
        box.setOnClickListener(v -> {
            if (!box.isPopupShowing() && options.getCount() > 0) {
                box.showDropDown();
            }
        });
        box.setOnItemClickListener((parent, v, position, id) -> {
            choose.accept((Place) parent.getItemAtPosition(position));
            hideKeyboard();
        });
        box.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                layout.setErrorEnabled(false);   // also removes the space for it
            } else if (owner.getLifecycle().getCurrentState() != Lifecycle.State.DESTROYED) {
                confirm();
            }
        });
        chosen.observe(owner, this::show);
    }

    public void setPlaces(List<Place> places) {
        this.places = places;
        options.setPlaces(places);
    }

    /**
     * Turns text that was typed but not picked from the list into a place, e.g. "fsktm".
     * Returns false, and says so under the box, if it isn't clear which place is meant.
     */
    public boolean confirm() {
        String typed = box.getText().toString().trim();
        Place current = chosen.getValue();
        layout.setErrorEnabled(false);   // also removes the space for it
        if (current != null && RoutesViewModel.displayName(current).trim().equals(typed)) {
            return true;
        }
        if (typed.isEmpty()) {
            if (current != null) {
                choose.accept(null);
            }
            return true;
        }
        Place match = RoutesViewModel.matchPlace(places, typed);
        if (match == null) {
            layout.setError(layout.getContext().getString(R.string.routes_error_pick_place));
            return false;
        }
        choose.accept(match);
        return true;
    }

    public void hideKeyboard() {
        InputMethodManager keyboard = (InputMethodManager)
                box.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) {
            keyboard.hideSoftInputFromWindow(box.getWindowToken(), 0);
        }
    }

    /** "false" = don't treat it as typing, which would open the list. */
    private void show(@Nullable Place place) {
        box.setText(RoutesViewModel.displayName(place), false);
        options.showAll();
        layout.setErrorEnabled(false);   // also removes the space for it
    }
}
