package com.retail.customershoppingapp.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.retail.customershoppingapp.model.BannerResponse;
import com.retail.customershoppingapp.network.ApiService;
import com.retail.customershoppingapp.network.Resource;
import com.retail.customershoppingapp.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BannerRepository {

    private final ApiService apiService;

    public BannerRepository(Context context) {
        this.apiService = RetrofitClient.getInstance(context).getApi();
    }

    public LiveData<Resource<List<BannerResponse>>> getActiveHomeBanners() {
        MutableLiveData<Resource<List<BannerResponse>>> result = new MutableLiveData<>();
        result.setValue(Resource.loading(null));

        apiService.getActiveBanners("HOME_CAROUSEL").enqueue(new Callback<List<BannerResponse>>() {
            @Override
            public void onResponse(@NonNull Call<List<BannerResponse>> call,
                                   @NonNull Response<List<BannerResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.setValue(Resource.success(response.body()));
                } else {
                    result.setValue(Resource.error("Unable to load banners", null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<BannerResponse>> call, @NonNull Throwable t) {
                result.setValue(Resource.error("Network error: " + t.getLocalizedMessage(), null));
            }
        });

        return result;
    }
}