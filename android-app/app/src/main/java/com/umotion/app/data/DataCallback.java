package com.umotion.app.data;

/**
 * Callback used by every Repository method that talks to Firebase.
 * ViewModels implement this and post the result to LiveData.
 */
public interface DataCallback<T> {
    void onSuccess(T data);

    void onError(Exception e);
}
