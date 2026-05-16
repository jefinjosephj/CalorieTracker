package com.example.calorietracker;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private TextView historyTodayTotalText;
    private TextView historyYesterdayTotalText;
    private TextView historyTodayEmptyText;
    private TextView historyYesterdayEmptyText;
    private FoodLogAdapter todayAdapter;
    private FoodLogAdapter yesterdayAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.historyRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Button backHomeButton = findViewById(R.id.backHomeButton);
        Button backFromHistoryButton = findViewById(R.id.backFromHistoryButton);
        historyTodayTotalText = findViewById(R.id.historyTodayTotalText);
        historyYesterdayTotalText = findViewById(R.id.historyYesterdayTotalText);
        historyTodayEmptyText = findViewById(R.id.historyTodayEmptyText);
        historyYesterdayEmptyText = findViewById(R.id.historyYesterdayEmptyText);
        RecyclerView todayRecyclerView = findViewById(R.id.todayRecyclerView);
        RecyclerView yesterdayRecyclerView = findViewById(R.id.yesterdayRecyclerView);
        backFromHistoryButton.setOnClickListener(v -> finish());
        backHomeButton.setOnClickListener(v -> finish());

        todayAdapter = new FoodLogAdapter();
        yesterdayAdapter = new FoodLogAdapter();
        todayRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        yesterdayRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        todayRecyclerView.setAdapter(todayAdapter);
        yesterdayRecyclerView.setAdapter(yesterdayAdapter);

        loadHistoryData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHistoryData();
        if (FirebaseSyncManager.isSignedIn()) {
            FirebaseSyncManager.refreshCurrentUserCache(this, new FirebaseSyncManager.CompletionCallback() {
                @Override
                public void onSuccess() {
                    loadHistoryData();
                }

                @Override
                public void onError(String message) {
                    loadHistoryData();
                }
            });
        }
    }

    private void loadHistoryData() {
        List<FoodLog> allLogs = AppPreferences.getFoodLogs(this);
        List<FoodLog> todayLogs = new ArrayList<>();
        List<FoodLog> yesterdayLogs = new ArrayList<>();

        for (FoodLog foodLog : allLogs) {
            if (isRelativeDay(foodLog.getTimestamp(), 0)) {
                todayLogs.add(foodLog);
            } else if (isRelativeDay(foodLog.getTimestamp(), -1)) {
                yesterdayLogs.add(foodLog);
            }
        }

        historyTodayTotalText.setText(getString(
                R.string.history_today_total_format,
                format(getTotalCalories(todayLogs))
        ));
        todayAdapter.submitList(reverseCopy(todayLogs));
        historyTodayEmptyText.setVisibility(todayLogs.isEmpty() ? TextView.VISIBLE : TextView.GONE);

        historyYesterdayTotalText.setText(getString(
                R.string.history_yesterday_total_format,
                format(getTotalCalories(yesterdayLogs))
        ));
        yesterdayAdapter.submitList(reverseCopy(yesterdayLogs));
        historyYesterdayEmptyText.setVisibility(yesterdayLogs.isEmpty() ? TextView.VISIBLE : TextView.GONE);
    }

    private List<FoodLog> reverseCopy(List<FoodLog> source) {
        List<FoodLog> reversed = new ArrayList<>();
        for (int i = source.size() - 1; i >= 0; i--) {
            reversed.add(source.get(i));
        }
        return reversed;
    }

    private boolean isRelativeDay(long timestamp, int dayOffset) {
        Calendar target = Calendar.getInstance();
        target.add(Calendar.DAY_OF_YEAR, dayOffset);
        Calendar logCalendar = Calendar.getInstance();
        logCalendar.setTimeInMillis(timestamp);
        return target.get(Calendar.YEAR) == logCalendar.get(Calendar.YEAR)
                && target.get(Calendar.DAY_OF_YEAR) == logCalendar.get(Calendar.DAY_OF_YEAR);
    }

    private double getTotalCalories(List<FoodLog> foodLogs) {
        double total = 0;
        for (FoodLog foodLog : foodLogs) {
            total += foodLog.getCalories();
        }
        return total;
    }

    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }
}
