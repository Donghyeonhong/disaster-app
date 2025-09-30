package com.example.safealert;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private TextView textLocate;

    private TextView weatherText;
    private final String API_KEY = "447420738511c9fdc66afde9f779d77a";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        textLocate = findViewById(R.id.text_location);
        weatherText = findViewById(R.id.text_weather);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // 위치 권한 확인 및 요청, 권한 있으면 위치 업데이트 시작
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            startLocationUpdates();
        }

    }

    public void onClicked(View view){
        Intent intent = null;
        if (view.getId() == R.id.button_shelter){   // 대피소 찾기 버튼 클릭
            intent = new Intent(MainActivity.this, MapsActivity.class);
            startActivity(intent);
        }
        if (view.getId() == R.id.button_emergency){  // 긴급 신고하기 버튼 클릭
            showEmergencyDialog();
        }
        if (view.getId() == R.id.button_fire){     // 화재 버튼 클릭
            intent = new Intent(MainActivity.this, Fire.class);
            startActivity(intent);
        }
        if (view.getId() == R.id.button_earthquake){     // 지진 버튼 클릭
            intent = new Intent(MainActivity.this, Earthquake.class);
            startActivity(intent);
        }
        if (view.getId() == R.id.button_typhoon){     // 태풍 버튼 클릭
            intent = new Intent(MainActivity.this, Typhoon.class);
            startActivity(intent);
        }
        if (view.getId() == R.id.button_sinkhole){    // 싱크홀 버튼 클릭
            intent = new Intent(MainActivity.this, Sinkhole.class);
            startActivity(intent);
        }
    }

    private void showEmergencyDialog() {      // 112, 119 둘 중 하나 선택 후 해당 번호 다이얼 창에 뜨는 함수
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("긴급 신고");
        String[] options = {"112 (경찰)", "119 (소방)"};
        builder.setItems(options, (dialog, which) -> {
            String phoneNumber = "";
            if (which == 0) {
                phoneNumber = "112";
            } else if (which == 1) {
                phoneNumber = "119";
            }
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(intent);
        });
        builder.setNegativeButton("취소", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void startLocationUpdates() {   // 위치 업데이트 요청 시작
        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setPriority(Priority.PRIORITY_HIGH_ACCURACY); // 정확도 높은 위치 요청
        locationRequest.setInterval(10000); // 10초마다 업데이트
        locationRequest.setFastestInterval(5000); // 최소 5초 간격

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null) return;

                Location location = locationResult.getLastLocation();
                if (location != null) {
                    double lat = location.getLatitude();
                    double lon = location.getLongitude();
                    getAddressFromLocation(lat, lon);    // 받아온 위치를 기반한 주소 가져오는 함수
                    fetchWeatherData(lat, lon);          // 받아온 위치를 기반한 날씨 정보 요청하는 함수
                }
            }
        };

        // 권한 체크 후 위치 업데이트 요청
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        }
    }
    private void fetchWeatherData(double lat, double lon) {   // OpenWeatherMap API를 호출해 날씨 데이터 반환
        String urlStr = "https://api.openweathermap.org/data/2.5/weather"
                + "?lat=" + lat
                + "&lon=" + lon
                + "&units=metric"
                + "&lang=kr"
                + "&appid=" + API_KEY;

        new Thread(() -> {
            try {
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();

                JSONObject jsonObject = new JSONObject(result.toString());
                String weather = jsonObject.getJSONArray("weather")
                        .getJSONObject(0).getString("description");
                double temp = jsonObject.getJSONObject("main").getDouble("temp");
                int humidity = jsonObject.getJSONObject("main").getInt("humidity");

                String weatherInfo = "현재 날씨: " + weather + "\n"
                        + "기온: " + temp + "°C\n"
                        + "습도: " + humidity + "%";

                runOnUiThread(() -> weatherText.setText(weatherInfo));

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> weatherText.setText("날씨 정보를 불러올 수 없습니다."));
            }
        }).start();
    }

    // 위도와 경도를 받아 주소로 변환 후 화면에 표시
    private void getAddressFromLocation(double lat, double lon) {  // 위도와 경도를 가져와서 시,군,구로 나타내는 함수
        Geocoder geocoder = new Geocoder(this, Locale.KOREA);
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lon, 1);
            if (!addresses.isEmpty()) {
                Address address = addresses.get(0);
                String adminArea = address.getAdminArea();        // 시/도
                String locality = address.getLocality();          // 시/군/구
                String subLocality = address.getSubLocality();    // 동/읍/면

                String region = (adminArea != null ? adminArea : "");
                if (locality != null) {
                    region += " " + locality;
                } else if (subLocality != null) {
                    region += " " + subLocality;
                }

                textLocate.setText("현재 위치: " + region);
            } else {
                textLocate.setText("주소를 불러올 수 없습니다.");
            }
        } catch (IOException e) {
            e.printStackTrace();
            textLocate.setText("주소를 불러올 수 없습니다.");
        }
    }

    // 앱이 일시정지 상태가 되면 위치 업데이트 중지
    @Override
    protected void onPause() {
        super.onPause();
        if (locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    // 권한 요청 결과 처리
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE &&
                grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();  // 권한 승인 시 위치 업데이트 시작
        } else {
            Toast.makeText(this, "위치 권한이 필요합니다", Toast.LENGTH_SHORT).show();
        }
    }
}