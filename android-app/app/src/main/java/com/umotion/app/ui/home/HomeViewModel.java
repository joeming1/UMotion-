package com.umotion.app.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.Weather;
import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.data.repository.WeatherRepository;

/** Owner: Member 4. Combines data from other modules for the dashboard (FR-10). */
public class HomeViewModel extends ViewModel {

    private final WeatherRepository weatherRepository = new WeatherRepository();
    private final TimetableRepository timetableRepository = new TimetableRepository();

    private final MutableLiveData<Resource<Weather>> weather = new MutableLiveData<>();
    /** SUCCESS with null data means no more classes today. */
    private final MutableLiveData<Resource<TimetableSlot>> nextClass = new MutableLiveData<>();

    public HomeViewModel() {
        refresh();
    }

    public LiveData<Resource<Weather>> getWeather() {
        return weather;
    }

    public LiveData<Resource<TimetableSlot>> getNextClass() {
        return nextClass;
    }

    /** Reloads both cards. Safe to call again while a load is running. */
    public void refresh() {
        weather.setValue(Resource.loading());
        weatherRepository.getWeather(callback(weather));

        nextClass.setValue(Resource.loading());
        timetableRepository.getNextClass(callback(nextClass));
    }

    private static <T> DataCallback<T> callback(MutableLiveData<Resource<T>> target) {
        return new DataCallback<T>() {
            @Override
            public void onSuccess(T data) {
                target.setValue(Resource.success(data));
            }

            @Override
            public void onError(Exception e) {
                target.setValue(Resource.error(e.getMessage()));
            }
        };
    }
}
