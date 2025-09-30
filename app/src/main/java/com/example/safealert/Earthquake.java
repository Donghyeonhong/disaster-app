package com.example.safealert;

import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

import java.util.Locale;

public class Earthquake extends AppCompatActivity {

    private TextToSpeech tts;
    private boolean isSpeaking = false;
    private Button btnToggleTTS;
    private TextView textToRead;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.earthquake);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.earthquake), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        btnToggleTTS = findViewById(R.id.btnToggleTTS);
        textToRead = findViewById(R.id.textToRead);
        BottomNavigationView bottomNavigationView = findViewById(R.id.earthquake_bottom_navigation);

        // TTS 초기화
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    int result = tts.setLanguage(Locale.KOREAN);
                    if (result == TextToSpeech.LANG_MISSING_DATA ||
                            result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        btnToggleTTS.setEnabled(false);
                    }
                }
            }
        });

        // 버튼 클릭 이벤트
        btnToggleTTS.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!isSpeaking) {
                    String text = textToRead.getText().toString();
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
                    btnToggleTTS.setText("TTS 정지");
                    isSpeaking = true;
                } else {
                    if (tts != null) {
                        tts.stop();
                    }
                    btnToggleTTS.setText("TTS 읽기 시작");
                    isSpeaking = false;
                }
            }
        });

        // 하단 네비게이션 바 메인화면 버튼 클릭 이벤트
        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Log.d("NAV_TEST", "Item selected: " + item.getItemId());
                if (item.getItemId() == 2131362122) {
                    Log.d("NAV_TEST", "Home button clicked");
                    Intent intent = new Intent(Earthquake.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }



}
