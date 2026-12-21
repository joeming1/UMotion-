package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.repository.TimetableRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Holds UI state for TimetableFragment and talks only to repositories. Owner: Member 2.
 * The Fragment calls {@link #loadAll()} when the screen opens. After a save or delete succeeds,
 * everything reloads, so the weekly list, today's schedule and the next class stay in step.
 */
public class TimetableViewModel extends ViewModel {

    private final TimetableRepository repository = new TimetableRepository();

    private final MutableLiveData<Resource<List<TimetableSlot>>> slots = new MutableLiveData<>();
    private final MutableLiveData<Resource<List<TimetableSlot>>> todaySchedule = new MutableLiveData<>();
    private final MutableLiveData<Resource<TimetableSlot>> nextClass = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> saveResult = new MutableLiveData<>();

    /** FR-04: every weekly slot, Monday first, then by start time. */
    public LiveData<Resource<List<TimetableSlot>>> getSlots() {
        return slots;
    }

    /** FR-05: today's classes (campus date) in time order. Empty list = no classes today. */
    public LiveData<Resource<List<TimetableSlot>>> getTodaySchedule() {
        return todaySchedule;
    }

    /** FR-06: the next class today. SUCCESS with null data = no more classes today. */
    public LiveData<Resource<TimetableSlot>> getNextClass() {
        return nextClass;
    }

    /**
     * Result of the last save or delete. SUCCESS = close the form / show "Saved";
     * ERROR = keep the form open and show the message. Call {@link #clearSaveResult()}
     * once the Fragment has handled it, so it isn't handled again after a screen rotation.
     */
    public LiveData<Resource<Void>> getSaveResult() {
        return saveResult;
    }

    /** Loads (or reloads) the weekly list, today's schedule and the next class. */
    public void loadAll() {
        slots.setValue(Resource.loading());
        todaySchedule.setValue(Resource.loading());
        nextClass.setValue(Resource.loading());

        repository.getSlots(into(slots));
        repository.getSchedule(LocalDate.now(TimetableRepository.CAMPUS_ZONE), into(todaySchedule));
        repository.getNextClass(into(nextClass));
    }

    /** FR-04: add (slot.id == null) or update a slot, then reload on success. */
    public void saveSlot(TimetableSlot slot) {
        saveResult.setValue(Resource.loading());
        repository.saveSlot(slot, afterChange());
    }

    /** FR-04: delete a slot, then reload on success. */
    public void deleteSlot(String slotId) {
        saveResult.setValue(Resource.loading());
        repository.deleteSlot(slotId, afterChange());
    }

    /** Call after the Fragment has reacted to a save/delete result. */
    public void clearSaveResult() {
        saveResult.setValue(null);
    }

    // ---- helpers ----

    /** A callback that puts the repository's answer into the given LiveData. */
    private static <T> DataCallback<T> into(MutableLiveData<Resource<T>> target) {
        return new DataCallback<T>() {
            @Override
            public void onSuccess(T data) {
                target.setValue(Resource.success(data));
            }

            @Override
            public void onError(Exception e) {
                target.setValue(Resource.error(messageOf(e)));
            }
        };
    }

    /** Reports the save/delete result, and reloads everything if it worked. */
    private DataCallback<Void> afterChange() {
        return new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                saveResult.setValue(Resource.success(null));
                loadAll();
            }

            @Override
            public void onError(Exception e) {
                saveResult.setValue(Resource.error(messageOf(e)));
            }
        };
    }

    /** Some Firebase errors have no message: never show the user "null". */
    private static String messageOf(@Nullable Exception e) {
        String message = e == null ? null : e.getMessage();
        return message == null || message.trim().isEmpty()
                ? "Something went wrong. Please try again."
                : message;
    }
}
