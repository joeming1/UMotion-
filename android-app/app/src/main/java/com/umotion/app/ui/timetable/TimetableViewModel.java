package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.repository.PlaceRepository;
import com.umotion.app.data.repository.RouteRepository;
import com.umotion.app.data.repository.TimetableRepository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Holds UI state for TimetableFragment and talks only to repositories. Owner: Member 2.
 * The Fragment calls {@link #loadAll()} when the screen opens. After a save or delete succeeds,
 * everything reloads, so the weekly list, today's schedule and the next class stay in step.
 */
public class TimetableViewModel extends ViewModel {

    private final TimetableRepository repository = new TimetableRepository();
    private final RouteRepository routeRepository = new RouteRepository();
    private final PlaceRepository placeRepository = new PlaceRepository();

    private final MutableLiveData<Resource<List<TimetableSlot>>> slots = new MutableLiveData<>();
    private final MutableLiveData<Resource<List<TimetableSlot>>> todaySchedule = new MutableLiveData<>();
    private final MutableLiveData<Resource<TimetableSlot>> nextClass = new MutableLiveData<>();
    private final MutableLiveData<Resource<CampusPlaces>> places = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> saveResult = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Long>> walkMinutes =
            new MutableLiveData<>(Collections.emptyMap());
    /** Pairs already looked up, so the refresh every minute doesn't ask Firestore again. */
    private final Set<String> requestedWalks = new HashSet<>();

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
     * FR-05: walking minutes between today's classes, by {@link WalkTimes#key}. Never null.
     * It fills in as answers arrive. A pair with no route, or whose lookup failed, is left out.
     */
    public LiveData<Map<String, Long>> getWalkMinutes() {
        return walkMinutes;
    }

    /** Campus places for the form's list and the names on the cards. ERROR if there are none. */
    LiveData<Resource<CampusPlaces>> getPlaces() {
        return places;
    }

    /** Loads the campus places, unless they are already loaded or on their way. */
    void loadPlaces() {
        Resource<CampusPlaces> current = places.getValue();
        if (current != null && current.status != Resource.Status.ERROR) {
            return;
        }
        places.setValue(Resource.loading());
        placeRepository.getPlaces(new DataCallback<List<Place>>() {
            @Override
            public void onSuccess(List<Place> data) {
                CampusPlaces loaded = new CampusPlaces(data);
                places.setValue(loaded.isEmpty()
                        ? Resource.error("No campus places found.")
                        : Resource.success(loaded));
            }

            @Override
            public void onError(Exception e) {
                places.setValue(Resource.error(messageOf(e)));
            }
        });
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
        loadPlaces();
        requestedWalks.clear();   // try again any walking times that were not found
        slots.setValue(Resource.loading());
        todaySchedule.setValue(Resource.loading());
        nextClass.setValue(Resource.loading());

        // One read is enough: today's schedule and the next class come from the same slots.
        repository.getSlots(new DataCallback<List<TimetableSlot>>() {
            @Override
            public void onSuccess(List<TimetableSlot> data) {
                slots.setValue(Resource.success(data));
                refreshToday();
            }

            @Override
            public void onError(Exception e) {
                String message = messageOf(e);
                slots.setValue(Resource.error(message));
                todaySchedule.setValue(Resource.error(message));
                nextClass.setValue(Resource.error(message));
            }
        });
    }

    /**
     * Works out today's schedule and the next class again from the loaded slots, without reading
     * Firestore. The screen calls it when it opens and every minute after that.
     */
    public void refreshToday() {
        Resource<List<TimetableSlot>> loaded = slots.getValue();
        if (loaded == null || loaded.status != Resource.Status.SUCCESS) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(TimetableRepository.CAMPUS_ZONE);
        List<TimetableSlot> today = TimetableRepository.scheduleFor(loaded.data, now.toLocalDate());
        todaySchedule.setValue(Resource.success(today));
        nextClass.setValue(Resource.success(TimetableRepository.pickNextClass(loaded.data, now)));
        loadWalks(today);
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

    /** Looks up the walk between each class and the one after it, unless it was already looked up. */
    private void loadWalks(List<TimetableSlot> today) {
        for (int i = 1; i < today.size(); i++) {
            String from = today.get(i - 1).placeId;
            String to = today.get(i).placeId;
            if (from == null || to == null || from.equals(to)
                    || TimetableSlot.isOnline(today.get(i - 1)) || TimetableSlot.isOnline(today.get(i))
                    || !requestedWalks.add(WalkTimes.key(from, to))) {
                continue;
            }
            routeRepository.getRoutesBetween(from, to, new DataCallback<List<Route>>() {
                @Override
                public void onSuccess(List<Route> routes) {
                    Long minutes = WalkTimes.shortestMinutes(routes);
                    if (minutes != null) {
                        Map<String, Long> updated = new HashMap<>(walkMinutes.getValue());
                        updated.put(WalkTimes.key(from, to), minutes);
                        walkMinutes.setValue(updated);
                    }
                }

                @Override
                public void onError(Exception e) {
                    // The walking time is extra: today's classes are still shown without it.
                }
            });
        }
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
