// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class MenuUi {
    private final Context context;
    final int surface, panel, ink, muted, ripple;

    MenuUi(Context context) {
        this.context = context;
        boolean dark = (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        surface = dark ? 0xff111111 : 0xfffafafa;
        panel = dark ? 0xff202020 : 0xffeeeeee;
        ink = dark ? 0xfff5f5f5 : 0xff171717;
        muted = dark ? 0xffb8b8b8 : 0xff545454;
        ripple = dark ? 0x26ffffff : 0x20000000;
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    TextView text(String value, int size, int color, boolean emphasis) {
        TextView label = new TextView(context);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(color);
        if (emphasis) label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return label;
    }

    Button button(String label, int background, int foreground) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(foreground);
        button.setTextSize(14);
        button.setMinHeight(dp(48));
        button.setPaddingRelative(dp(14), dp(6), dp(14), dp(6));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f7f7f), shape(background, 12), null));
        return button;
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(dp(radius));
        return result;
    }

    void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        // Physical top margin works in both layout directions.
        params.topMargin = dp(top);
        parent.addView(child, params);
    }

    int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
