package io.github.bgkavinga.keepup.ui;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The small set of screen parts both apps share: a scrolling page, cards, text styles and buttons. */
public final class Ui {
    public static final int GOOD = 0, WARN = 1, NEUTRAL = 2;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    public final int text, muted, primary, onPrimary, surface, outline;
    /** The scrolling part of the page, and the buttons that stay visible below it. */
    public final LinearLayout page, actions;
    private final Activity a;
    private final boolean night;
    private final ScrollView scroll;

    public Ui(Activity a) {
        this.a = a;
        night = (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        text = night ? 0xFFE3EAE6 : 0xFF17211C;
        muted = night ? 0xFFB3C0B9 : 0xFF4A5A52;
        primary = night ? 0xFF7ED9B8 : 0xFF0B6B57;
        onPrimary = night ? 0xFF00382B : 0xFFFFFFFF;
        surface = night ? 0xFF1A221E : 0xFFFFFFFF;
        outline = night ? 0xFF3A4741 : 0xFFD0DCD6;

        // Keep lines a comfortable length on tablets and in landscape.
        int side = Math.max(dp(20), (a.getResources().getDisplayMetrics().widthPixels - dp(600)) / 2);
        page = column();
        page.setPadding(side, dp(20), side, dp(24));
        scroll = new ScrollView(a);
        scroll.setClipToPadding(false);
        scroll.addView(page);
        actions = column();
        actions.setPadding(side, dp(8), side, dp(12));
        LinearLayout root = column();
        root.addView(scroll, new LinearLayout.LayoutParams(MATCH, 0, 1));
        root.addView(actions, new LinearLayout.LayoutParams(MATCH, WRAP));
        root.setOnApplyWindowInsetsListener((v, i) -> {
            v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(), i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            return i.consumeSystemWindowInsets();
        });
        a.setContentView(root);
    }

    public int dp(float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    /** Empties the page before it is drawn again. Go to the top for a new page, but not for a small change. */
    public void clear(boolean toTop) {
        page.removeAllViews();
        actions.removeAllViews();
        if (toTop) scroll.scrollTo(0, 0);
    }

    /** Logo and app name at the top of the page. */
    public void header(int icon, String name) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView i = new ImageView(a);
        i.setImageResource(icon);
        i.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(i, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView t = label(name, 18, text, true);
        t.setPadding(dp(12), 0, 0, 0);
        row.addView(t);
        add(page, row, 20);
    }

    public TextView headline(String s) { TextView t = label(s, 26, text, true); heading(t); add(page, t, 12); return t; }
    public TextView title(ViewGroup in, String s) { TextView t = label(s, 18, text, true); heading(t); add(in, t, 8); return t; }
    public TextView body(ViewGroup in, String s) { TextView t = label(s, 16, text, false); add(in, t, 14); return t; }
    public TextView small(ViewGroup in, String s) { TextView t = label(s, 14, muted, false); add(in, t, 12); return t; }

    /** A large number in the middle of the page. */
    public TextView big(String s) {
        TextView t = label(s, 88, primary, true);
        t.setGravity(Gravity.CENTER);
        add(page, t, 12);
        return t;
    }

    /** A box of text the user can change. */
    public EditText input(String name) {
        EditText e = new EditText(a);
        e.setContentDescription(name);
        e.setTextSize(16);
        e.setTextColor(text);
        e.setGravity(Gravity.TOP);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setPadding(dp(16), dp(16), dp(16), dp(16));
        e.setBackground(shape(surface, 20, outline));
        add(page, e, 12);
        return e;
    }

    /** A numbered instruction. */
    public void step(ViewGroup in, int number, CharSequence s) {
        LinearLayout row = new LinearLayout(a);
        TextView n = label(String.valueOf(number), 14, onPrimary, true);
        n.setGravity(Gravity.CENTER);
        n.setBackground(shape(primary, 14, 0));
        row.addView(n, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView t = label(s, 16, text, false);
        t.setPadding(dp(12), dp(2), 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1));
        add(in, row, 14);
    }

    public void bullet(ViewGroup in, String s) {
        LinearLayout row = new LinearLayout(a);
        row.addView(label("•", 16, primary, true), new LinearLayout.LayoutParams(dp(20), WRAP));
        row.addView(label(s, 16, text, false), new LinearLayout.LayoutParams(0, WRAP, 1));
        add(in, row, 8);
    }

    /** A name on the left and its value on the right. */
    public void detail(ViewGroup in, String name, String value) {
        LinearLayout row = new LinearLayout(a);
        row.addView(label(name, 14, muted, false), new LinearLayout.LayoutParams(0, WRAP, 2));
        row.addView(label(value, 14, text, false), new LinearLayout.LayoutParams(0, WRAP, 3));
        add(in, row, 10);
    }

    public LinearLayout card() {
        LinearLayout c = column();
        c.setPadding(dp(18), dp(18), dp(18), dp(6));
        c.setBackground(shape(surface, 20, outline));
        add(page, c, 16);
        return c;
    }

    /** A coloured card that says how things are. Words carry the meaning too, never colour alone. */
    public TextView status(int tone, String title, String body) {
        int fill = tone == GOOD ? (night ? 0xFF12392C : 0xFFD7F2E4) : tone == WARN ? (night ? 0xFF463500 : 0xFFFFEFC7) : (night ? 0xFF27312C : 0xFFE4EBE7);
        LinearLayout c = column();
        c.setPadding(dp(18), dp(18), dp(18), dp(6));
        c.setBackground(shape(fill, 20, 0));
        TextView t = label((tone == GOOD ? "✓  " : tone == WARN ? "!  " : "") + title, 20, text, true);
        t.setContentDescription(title);
        heading(t);
        add(c, t, 6);
        TextView b = body(c, body);
        c.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(page, c, 16);
        return b;
    }

    /** "Step 2 of 4" with a bar. */
    public void progress(int step, int of) {
        TextView t = label("Step " + step + " of " + of, 14, muted, true);
        add(page, t, 8);
        LinearLayout bar = new LinearLayout(a);
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 1; i <= of; i++) {
            View v = new View(a);
            v.setBackground(shape(i <= step ? primary : outline, 3, 0));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(6), 1);
            if (i < of) p.setMarginEnd(dp(6));
            bar.addView(v, p);
        }
        add(page, bar, 20);
    }

    /** The one main action on a screen. */
    public Button primary(ViewGroup in, String s, Runnable r) { return button(in, s, r, onPrimary, shape(primary, 26, 0)); }
    public Button secondary(ViewGroup in, String s, Runnable r) { return button(in, s, r, primary, shape(0, 26, primary)); }
    public Button quiet(ViewGroup in, String s, Runnable r) { return button(in, s, r, primary, shape(0, 26, 0)); }

    private Button button(ViewGroup in, String s, Runnable r, int color, GradientDrawable back) {
        Button b = new Button(a, null, android.R.attr.borderlessButtonStyle);
        b.setText(s);
        b.setTextSize(16);
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(color);
        b.setMinHeight(dp(52));
        b.setPadding(dp(20), dp(8), dp(20), dp(8));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(color & 0x00FFFFFF | 0x33000000), back, shape(0xFFFFFFFF, 26, 0)));
        b.setOnClickListener(v -> r.run());
        add(in, b, 8);
        return b;
    }

    public void add(ViewGroup in, View v, int below) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(MATCH, WRAP);
        p.bottomMargin = dp(below);
        in.addView(v, p);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView label(CharSequence s, int sp, int color, boolean strong) {
        TextView t = new TextView(a);
        t.setText(bold(s));
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.15f);
        if (strong) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    /** Shows **words** in bold, for the names of things to look for or tap. */
    private static CharSequence bold(CharSequence s) {
        SpannableStringBuilder b = new SpannableStringBuilder(s);
        for (int from, to; (from = b.toString().indexOf("**")) >= 0 && (to = b.toString().indexOf("**", from + 2)) >= 0; ) {
            b.setSpan(new StyleSpan(Typeface.BOLD), from + 2, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.delete(to, to + 2).delete(from, from + 2);
        }
        return b;
    }

    private static void heading(View v) { if (Build.VERSION.SDK_INT >= 28) v.setAccessibilityHeading(true); }

    private GradientDrawable shape(int fill, int radius, int line) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (line != 0) g.setStroke(dp(1), line);
        return g;
    }
}
