package com.example.sevenwondersscore;

import android.content.Context;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.TooltipCompat;

final class ScoreSymbol {
    private ScoreSymbol() {}

    static ImageView create(Context context, ScoreSheet sheet, ScoreSheet.Category category) {
        boolean classic = sheet == ScoreSheet.CLASSIC;
        switch (category) {
            case WONDERS:
                return icon(context, R.string.score_wonders,
                        classic ? R.drawable.score_classic_wonders : R.drawable.score_duel_wonders);
            case COINS:
                return icon(context, R.string.score_coins,
                        classic ? R.drawable.score_classic_coins : R.drawable.score_duel_coins);
            case MILITARY:
                return icon(context, R.string.score_military,
                        classic ? R.drawable.score_classic_military : R.drawable.score_duel_military);
            case BLUE:
                return icon(context, R.string.score_civilian,
                        classic ? R.drawable.score_classic_civilian : R.drawable.score_duel_civilian);
            case ORANGE:
                return icon(context, R.string.score_commercial, R.drawable.score_classic_commercial);
            case YELLOW:
                return icon(context, R.string.score_commercial, R.drawable.score_duel_commercial);
            case GREEN:
                return icon(context, R.string.score_scientific,
                        classic ? R.drawable.score_classic_scientific : R.drawable.score_duel_scientific);
            case GUILDS:
                return icon(context, R.string.score_guilds,
                        classic ? R.drawable.score_classic_guilds : R.drawable.score_duel_guilds);
            case PROGRESS:
                return icon(context, R.string.score_progress, R.drawable.score_duel_progress);
            case GRAND_TEMPLES:
                return icon(context, R.string.grand_temples, R.drawable.score_duel_grand_temples);
            case DIVINITIES:
                return icon(context, R.string.divinities, R.drawable.score_duel_divinities);
            default:
                throw new IllegalArgumentException("Unknown score category: " + category);
        }
    }

    private static ImageView icon(Context context, @StringRes int labelId, @DrawableRes int drawableId) {
        ImageView icon = new ImageView(context);
        icon.setImageResource(drawableId);
        icon.setScaleType(ImageView.ScaleType.CENTER);
        icon.setMinimumHeight(Math.round(36 * context.getResources().getDisplayMetrics().density));
        String label = context.getString(labelId);
        icon.setContentDescription(label);
        TooltipCompat.setTooltipText(icon, label);
        return icon;
    }
}
