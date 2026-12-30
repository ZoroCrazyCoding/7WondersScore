package com.example.sevenwondersscore;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.widget.TooltipCompat;

final class ScoreSymbol {
    private ScoreSymbol() {}

    static View create(Context context, ScoreSheet.Category category) {
        View symbol;
        if (category.symbol != null) {
            TextView text = new TextView(context);
            text.setText(category.symbol);
            text.setTextSize(24);
            text.setGravity(Gravity.CENTER);
            symbol = text;
        } else {
            boolean temples = category == ScoreSheet.Category.GRAND_TEMPLES;
            ImageView icon = new ImageView(context);
            icon.setImageResource(temples ? R.drawable.ic_grand_temples : R.drawable.ic_divinities);
            icon.setScaleType(ImageView.ScaleType.CENTER);
            String label = context.getString(temples ? R.string.grand_temples : R.string.divinities);
            icon.setContentDescription(label);
            TooltipCompat.setTooltipText(icon, label);
            symbol = icon;
        }
        symbol.setPadding(16, 8, 16, 8);
        return symbol;
    }
}
