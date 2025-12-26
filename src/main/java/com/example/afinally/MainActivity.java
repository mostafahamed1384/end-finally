package com.example.afinally;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    EditText edtCountry;
    Button btnSearch;
    TextView txtResult, txtInternetStatus;
    ImageView imgFlag;
    ListView listHistory;

    RequestQueue requestQueue;

    String BASE_URL = "https://restcountries.com/v2/name/";

    SharedPreferences prefs;
    ArrayAdapter<String> historyAdapter;

    List<String> historyNames = new ArrayList<>();
    Map<String, String> historyData = new HashMap<>();

    ConnectivityManager connectivityManager;

    private BroadcastReceiver networkReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            boolean connected = isConnected(context);
            if (connected) {
                txtInternetStatus.setText("اینترنت متصل است");
                txtInternetStatus.setBackgroundColor(0xFF4CAF50);
            } else {
                txtInternetStatus.setText("اینترنت قطع شد");
                txtInternetStatus.setBackgroundColor(0xFFF44336);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edtCountry = findViewById(R.id.edtCountry);
        btnSearch = findViewById(R.id.btnSearch);
        txtResult = findViewById(R.id.txtResult);
        txtInternetStatus = findViewById(R.id.txtInternetStatus);
        imgFlag = findViewById(R.id.imgFlag);
        listHistory = findViewById(R.id.listHistory);

        requestQueue = Volley.newRequestQueue(this);

        prefs = getSharedPreferences("history_full", MODE_PRIVATE);
        loadHistory();

        historyAdapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, historyNames);
        listHistory.setAdapter(historyAdapter);

        setupInternetStatus(); // 👈 باقی می‌ماند

        btnSearch.setOnClickListener(v -> {
            String country = edtCountry.getText().toString().trim();
            if (!country.isEmpty()) getCountryInfo(country);
        });

        listHistory.setOnItemClickListener((a, v, pos, id) -> {
            String name = historyNames.get(pos);
            showSavedCountry(name);
        });

        listHistory.setOnItemLongClickListener((a, v, pos, id) -> {
            String name = historyNames.get(pos);
            historyNames.remove(pos);
            historyData.remove(name);
            historyAdapter.notifyDataSetChanged();
            saveHistory();
            Toast.makeText(this, name + " حذف شد", Toast.LENGTH_SHORT).show();
            return true;
        });
    }


    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkReceiver, filter);
    }

    // 🔹 لغو ثبت برای جلوگیری از کرش
    @Override
    protected void onStop() {
        super.onStop();
        unregisterReceiver(networkReceiver);
    }

    private void setupInternetStatus() {
        connectivityManager =
                (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        connectivityManager.registerNetworkCallback(request,
                new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(Network network) {
                        runOnUiThread(() -> {
                            txtInternetStatus.setText("اینترنت متصل است");
                            txtInternetStatus.setBackgroundColor(0xFF4CAF50);
                        });
                    }

                    @Override
                    public void onLost(Network network) {
                        runOnUiThread(() -> {
                            txtInternetStatus.setText("اینترنت قطع شد");
                            txtInternetStatus.setBackgroundColor(0xFFF44336);
                        });
                    }
                });
    }


    private boolean isConnected(Context context) {
        ConnectivityManager cm =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm == null) return false;

        Network network = cm.getActiveNetwork();
        if (network == null) return false;

        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }


    private void getCountryInfo(String countryName) {
        String url = BASE_URL + countryName;

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        JSONObject country = response.getJSONObject(0);

                        String name = country.getString("name");
                        String capital = country.optString("capital", "ندارد");
                        String region = country.optString("region", "-");

                        JSONArray languagesArray = country.getJSONArray("languages");
                        StringBuilder languages = new StringBuilder();
                        for (int i = 0; i < languagesArray.length(); i++) {
                            languages.append(
                                    languagesArray.getJSONObject(i).getString("name")
                            ).append(" ");
                        }

                        JSONArray currenciesArray = country.getJSONArray("currencies");
                        String currency = currenciesArray.getJSONObject(0).getString("name");

                        String alpha2 = country.getString("alpha2Code").toLowerCase();
                        String flagUrl = "https://flagcdn.com/w320/" + alpha2 + ".png";

                        String result =
                                "نام کشور: " + name + "\n\n" +
                                        "پایتخت: " + capital + "\n" +
                                        "منطقه: " + region + "\n\n" +
                                        "زبان‌ها: " + languages + "\n\n" +
                                        "واحد پول: " + currency;

                        txtResult.setText(result);
                        loadFlag(flagUrl);

                        JSONObject saved = new JSONObject();
                        saved.put("text", result);
                        saved.put("flag", flagUrl);

                        saveCountry(name, saved.toString());

                    } catch (Exception e) {
                        txtResult.setText("خطا در پردازش اطلاعات");
                    }
                },
                error -> txtResult.setText("خطا در ارتباط با سرور")
        );

        requestQueue.add(request);
    }

    private void showSavedCountry(String name) {
        try {
            String json = historyData.get(name);
            if (json == null) return;

            JSONObject obj = new JSONObject(json);
            txtResult.setText(obj.getString("text"));
            loadFlag(obj.getString("flag"));

        } catch (Exception ignored) {}
    }

    private void loadFlag(String url) {
        ImageRequest req = new ImageRequest(
                url,
                bitmap -> imgFlag.setImageBitmap(bitmap),
                0, 0,
                ImageView.ScaleType.FIT_CENTER,
                null,
                error -> imgFlag.setImageResource(android.R.color.transparent)
        );
        requestQueue.add(req);
    }

    private void saveCountry(String name, String json) {
        historyData.put(name, json);
        if (!historyNames.contains(name))
            historyNames.add(name);
        saveHistory();
        historyAdapter.notifyDataSetChanged();
    }

    private void saveHistory() {
        SharedPreferences.Editor e = prefs.edit();
        e.putStringSet("names", new HashSet<>(historyNames));
        for (String n : historyNames) {
            e.putString("data_" + n, historyData.get(n));
        }
        e.apply();
    }

    private void loadHistory() {
        Set<String> names = prefs.getStringSet("names", new HashSet<>());
        historyNames.clear();
        historyNames.addAll(names);

        historyData.clear();
        for (String n : historyNames) {
            historyData.put(n, prefs.getString("data_" + n, null));
        }
    }
}
