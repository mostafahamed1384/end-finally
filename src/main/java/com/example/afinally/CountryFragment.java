package com.example.afinally;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

public class CountryFragment extends Fragment {

    private TextView txtResult;
    private ImageView imgFlag;
    private RequestQueue requestQueue;
    private SharedPreferences sharedPreferences;

    public static CountryFragment newInstance(String countryJson) {
        CountryFragment fragment = new CountryFragment();
        Bundle args = new Bundle();
        args.putString("country_data", countryJson);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_country, container, false);

        txtResult = view.findViewById(R.id.txtResult);
        imgFlag = view.findViewById(R.id.imgFlag);

        requestQueue = Volley.newRequestQueue(requireContext());
        sharedPreferences = requireContext().getSharedPreferences("search_data", Context.MODE_PRIVATE);

        if (getArguments() != null) {
            String jsonData = getArguments().getString("country_data");
            if (jsonData != null) showCountry(jsonData);
        }

        return view;
    }

    public void showCountry(String json) {
        try {
            JSONObject obj = new JSONObject(json);

            txtResult.setText(obj.getString("text"));
            loadFlag(obj.getString("flag"));


            sharedPreferences.edit()
                    .putString("last_country", obj.optString("name", ""))
                    .apply();

        } catch (Exception ignored) {}
    }

    private void loadFlag(String url) {
        ImageRequest imgReq = new ImageRequest(
                url,
                bitmap -> imgFlag.setImageBitmap(bitmap),
                0, 0,
                ImageView.ScaleType.FIT_CENTER,
                null,
                error -> imgFlag.setImageResource(android.R.color.transparent)
        );
        requestQueue.add(imgReq);
    }
}
