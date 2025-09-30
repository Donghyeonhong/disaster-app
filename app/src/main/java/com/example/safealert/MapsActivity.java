package com.example.safealert;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class MapsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1000;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.maps), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // 위치 권한 체크
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            showCurrentLocation();
            loadSheltersFromCSV();
        }

    }

    private void showCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15));
                mMap.addMarker(new MarkerOptions().position(currentLatLng).title("현재 위치"));
            } else {
                Toast.makeText(this, "현재 위치를 찾을 수 없습니다.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE &&
                grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            showCurrentLocation();
            /*fetchShelterData(SERVICE_KEY);*/
        } else {
            Toast.makeText(this, "위치 권한이 필요합니다.", Toast.LENGTH_SHORT).show();
        }
    }


    private void loadSheltersFromCSV() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location == null) {
                Toast.makeText(this, "현재 위치를 가져올 수 없습니다.", Toast.LENGTH_SHORT).show();
                return;
            }

            double currentLat = location.getLatitude();
            double currentLng = location.getLongitude();

            try {
                InputStream is = getResources().openRawResource(R.raw.shelter); // shelter.csv
                BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                String line;
                int lineCount = 0;

                while ((line = reader.readLine()) != null) {
                    lineCount++;
                    if (lineCount == 1) continue; // 헤더 생략

                    String[] tokens = line.split(",", -1);

                    Log.d("CSVParsing", "Line " + lineCount + " token count: " + tokens.length);

                    Log.d("CSVParsing", "tokens length: " + tokens.length);
                    if (tokens.length > 12) {
                        Log.d("CSVParsing", "lng: '" + tokens[11] + "', lat: '" + tokens[12] + "'");
                    } else {
                        Log.w("CSVParsing", "tokens 배열 길이 부족");
                    }

                    String name = tokens[5].trim();
                    String address = tokens[13].trim();

                    double lng = parseDoubleSafe(tokens[11]);
                    double lat = parseDoubleSafe(tokens[12]);

                    if (lat == 0 || lng == 0){
                        Log.w("CSVParsing", "위도 또는 경도 0, 스킵");
                        continue;
                    }


                    // 현재 위치와 shelter 간 거리 계산
                    float[] results = new float[1];
                    android.location.Location.distanceBetween(currentLat, currentLng, lat, lng, results);
                    float distanceInMeters = results[0];


                    LatLng position = new LatLng(lat, lng);
                    mMap.addMarker(new MarkerOptions()
                            .position(position)
                            .title(name)
                            .snippet(address + " (" + (int)distanceInMeters + "m 거리)"));
                }

                reader.close();
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "CSV 파일 파싱 중 오류 발생", Toast.LENGTH_SHORT).show();
            }
        });
    }


    private double parseDoubleSafe(String value) {
        try {
            // 앞뒤 따옴표 제거
            value = value.replace("\"", "").trim();
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
