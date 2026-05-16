package com.example.calorietracker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FoodLogAdapter extends RecyclerView.Adapter<FoodLogAdapter.FoodLogViewHolder> {

    private static final String DOT_SEPARATOR = " \u2022 ";

    private final List<FoodLog> foodLogs = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.US);

    public void submitList(List<FoodLog> logs) {
        int previousSize = foodLogs.size();
        foodLogs.clear();
        if (previousSize > 0) {
            notifyItemRangeRemoved(0, previousSize);
        }
        if (logs.isEmpty()) {
            return;
        }
        foodLogs.addAll(logs);
        notifyItemRangeInserted(0, logs.size());
    }

    @NonNull
    @Override
    public FoodLogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_food_log, parent, false);
        return new FoodLogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FoodLogViewHolder holder, int position) {
        holder.bind(foodLogs.get(position), timeFormat);
    }

    @Override
    public int getItemCount() {
        return foodLogs.size();
    }

    static class FoodLogViewHolder extends RecyclerView.ViewHolder {

        private final TextView foodNameText;
        private final TextView quantityTimeText;
        private final TextView caloriesText;
        private final TextView macrosText;

        FoodLogViewHolder(@NonNull View itemView) {
            super(itemView);
            foodNameText = itemView.findViewById(R.id.itemFoodNameText);
            quantityTimeText = itemView.findViewById(R.id.itemQuantityTimeText);
            caloriesText = itemView.findViewById(R.id.itemCaloriesText);
            macrosText = itemView.findViewById(R.id.itemMacrosText);
        }

        void bind(FoodLog foodLog, SimpleDateFormat timeFormat) {
            foodNameText.setText(foodLog.getFoodName());
            quantityTimeText.setText(itemView.getContext().getString(
                    R.string.quantity_time_format,
                    format(foodLog.getQuantity()),
                    timeFormat.format(new Date(foodLog.getTimestamp()))
            ));
            caloriesText.setText(itemView.getContext().getString(
                    R.string.calories_kcal_format,
                    format(foodLog.getCalories())
            ));
            macrosText.setText(itemView.getContext().getString(
                    R.string.macros_line_format,
                    format(foodLog.getProtein()),
                    format(foodLog.getCarbs()),
                    format(foodLog.getFats())
            ));
        }

        private String format(double value) {
            if (value == Math.floor(value)) {
                return String.valueOf((int) value);
            }
            return String.format(Locale.US, "%.1f", value);
        }
    }
}
