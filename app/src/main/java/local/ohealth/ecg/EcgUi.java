package local.ohealth.ecg;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class EcgUi {
    static final int TEXT = 0xffffeef2;
    static final int MUTED = 0xffd5b7c1;
    static final int ACCENT = 0xffff8198;
    static final int CARD = 0xff25191f;

    private EcgUi() { }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable panel(Context context, int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(context, radius));
        return background;
    }

    static TextView text(Context context, String value, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return view;
    }

    static LinearLayout column(Context context) {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    static LinearLayout card(Context context, int color, int radius, int padding) {
        LinearLayout view = column(context);
        view.setBackground(panel(context, color, radius));
        int px = dp(context, padding);
        view.setPadding(px, px, px, px);
        return view;
    }

    static void add(LinearLayout parent, View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(parent.getContext(), top);
        parent.addView(view, params);
    }

    static Button button(Context context, String value, boolean watch, boolean primary, Runnable action) {
        Button view = new Button(context);
        view.setText(value);
        view.setAllCaps(false);
        view.setGravity(Gravity.CENTER);
        view.setTextSize(watch ? 13 : 15);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        int foreground = primary ? 0xff240710 : TEXT;
        int background = primary ? ACCENT : 0xff38242e;
        view.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled}, new int[0]},
                new int[]{0xffaa8895, foreground}));
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                panel(context, background, watch ? 24 : 16), null));
        view.setMinHeight(dp(context, 48));
        view.setMinWidth(0);
        view.setPadding(dp(context, 8), dp(context, 6), dp(context, 8), dp(context, 6));
        view.setOnClickListener(ignored -> action.run());
        return view;
    }

    static LinearLayout row(Context context, View left, View right) {
        LinearLayout row = new LinearLayout(context);
        LinearLayout.LayoutParams first = new LinearLayout.LayoutParams(0, -2, 1);
        first.rightMargin = dp(context, 6);
        row.addView(left, first);
        row.addView(right, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    static void insets(View view) {
        view.setOnApplyWindowInsetsListener((target, window) -> {
            Insets bars = window.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            target.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return window;
        });
    }
}
