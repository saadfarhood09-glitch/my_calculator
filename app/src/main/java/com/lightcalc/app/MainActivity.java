package com.lightcalc.app;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.math.BigDecimal;
import java.math.MathContext;

public class MainActivity extends Activity {
    static final char MINUS = '\u2212', TIMES = '\u00d7', DIV = '\u00f7';
    static final int MATCH = -1, WRAP = -2;

    String exp = "";
    boolean done = false;
    TextView tvExp, tvRes;
    float density;

    int dp(int v) { return Math.round(v * density); }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        density = getResources().getDisplayMetrics().density;
        if (saved != null) exp = saved.getString("e", "");

        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        int bg = dark ? 0xFF111111 : 0xFFF4F4F5;
        int key = dark ? 0xFF1F1F23 : 0xFFFFFFFF;
        int keyTxt = dark ? 0xFFF4F4F5 : 0xFF18181B;
        int op = dark ? 0xFF2E2E35 : 0xFFE4E4E7;
        int acc = dark ? 0xFF3B82F6 : 0xFF2563EB;
        int sub = dark ? 0xFFA1A1AA : 0xFF71717A;

        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        if (!dark) {
            int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout disp = new LinearLayout(this);
        disp.setOrientation(LinearLayout.VERTICAL);
        disp.setGravity(Gravity.BOTTOM | Gravity.END);
        disp.setPadding(dp(12), dp(8), dp(12), dp(16));
        root.addView(disp, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        tvExp = new TextView(this);
        tvExp.setTextColor(keyTxt);
        tvExp.setGravity(Gravity.END);
        tvExp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 48);
        disp.addView(tvExp, new LinearLayout.LayoutParams(MATCH, WRAP));

        tvRes = new TextView(this);
        tvRes.setTextColor(sub);
        tvRes.setGravity(Gravity.END);
        tvRes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        tvRes.setMinHeight(dp(32));
        disp.addView(tvRes, new LinearLayout.LayoutParams(MATCH, WRAP));

        String[][] rows = {
            {"C", "( )", "%", "\u00f7"},
            {"7", "8", "9", "\u00d7"},
            {"4", "5", "6", "\u2212"},
            {"1", "2", "3", "+"},
            {"0", ".", "\u232b", "="}
        };
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (final String k : r) {
                boolean isEq = k.equals("=");
                boolean isNum = Character.isDigit(k.charAt(0)) || k.equals(".");
                int fill = isEq ? acc : isNum ? key : op;
                int txt = isEq ? 0xFFFFFFFF : isNum ? keyTxt : acc;
                Button bt = makeButton(k, fill, txt);
                bt.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        press(k);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, MATCH, 1f);
                lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                row.addView(bt, lp);
            }
            root.addView(row, new LinearLayout.LayoutParams(MATCH, dp(76)));
        }

        setContentView(root);
        show();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("e", exp);
    }

    Button makeButton(String t, int fill, int txt) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(txt);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        b.setPadding(0, 0, 0, 0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setStateListAnimator(null);
        StateListDrawable sl = new StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed}, shape(darken(fill)));
        sl.addState(new int[]{}, shape(fill));
        b.setBackground(sl);
        return b;
    }

    GradientDrawable shape(int c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(c);
        g.setCornerRadius(dp(20));
        return g;
    }

    static int darken(int c) {
        return Color.rgb((int) (Color.red(c) * .85), (int) (Color.green(c) * .85), (int) (Color.blue(c) * .85));
    }

    static boolean isOp(char c) { return c == '+' || c == MINUS || c == TIMES || c == DIV; }

    static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == c) n++;
        return n;
    }

    void press(String k) {
        char c0 = k.charAt(0);
        boolean num = Character.isDigit(c0) || k.equals(".");
        if (done) {
            if (num || k.equals("( )")) exp = "";
            done = false;
        }
        char last = exp.isEmpty() ? 0 : exp.charAt(exp.length() - 1);
        boolean val = Character.isDigit(last) || last == ')' || last == '%' || last == '.';

        switch (k) {
            case "C":
                exp = "";
                break;
            case "\u232b":
                if (!exp.isEmpty()) exp = exp.substring(0, exp.length() - 1);
                break;
            case "=":
                if (exp.isEmpty()) return;
                try {
                    String f = fmt(evaluate(exp));
                    if (f == null) throw new RuntimeException();
                    exp = f;
                    done = true;
                } catch (RuntimeException e) {
                    tvExp.setText("Error");
                    tvRes.setText("");
                    return;
                }
                break;
            case "( )": {
                int o = count(exp, '('), c = count(exp, ')');
                if (o > c && val) exp += ")";
                else exp += val ? ("" + TIMES + "(") : "(";
                break;
            }
            case ".": {
                int i = exp.length();
                while (i > 0 && (Character.isDigit(exp.charAt(i - 1)) || exp.charAt(i - 1) == '.')) i--;
                String m = exp.substring(i);
                if (m.indexOf('.') < 0) {
                    if (m.isEmpty()) {
                        if (last == ')' || last == '%') exp += TIMES;
                        exp += "0.";
                    } else exp += ".";
                }
                break;
            }
            case "%":
                if (val && last != '.') exp += "%";
                break;
            default:
                if (isOp(c0)) {
                    if (exp.isEmpty()) {
                        if (c0 == MINUS) exp = "" + MINUS;
                    } else if (isOp(last) || last == '(') {
                        if (c0 == MINUS && (last == TIMES || last == DIV || last == '(')) exp += c0;
                        else if (last != '(') exp = exp.substring(0, exp.length() - 1) + c0;
                    } else exp += c0;
                } else {
                    if (last == ')' || last == '%') exp += TIMES;
                    if (exp.equals("0")) exp = "";
                    exp += k;
                }
        }
        show();
    }

    void show() {
        tvExp.setText(exp.isEmpty() ? "0" : exp);
        int l = exp.length();
        tvExp.setTextSize(TypedValue.COMPLEX_UNIT_SP, l > 14 ? 28 : l > 8 ? 36 : 48);
        String r = "";
        if (!exp.isEmpty() && !done) {
            String body = exp.charAt(0) == MINUS ? exp.substring(1) : exp;
            boolean hasOp = false;
            for (int i = 0; i < body.length(); i++) {
                char c = body.charAt(i);
                if (isOp(c) || c == '%' || c == '(' || c == ')') { hasOp = true; break; }
            }
            if (hasOp) {
                try {
                    String f = fmt(evaluate(exp));
                    if (f != null && !f.equals(exp)) r = "= " + f;
                } catch (RuntimeException e) { /* incomplete expression */ }
            }
        }
        tvRes.setText(r);
    }

    static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        BigDecimal d = new BigDecimal(v).round(new MathContext(12)).stripTrailingZeros();
        if (d.signum() == 0) return "0";
        return d.toPlainString().replace('-', MINUS);
    }

    static double evaluate(String s) {
        int open = count(s, '(') - count(s, ')');
        StringBuilder sb = new StringBuilder(s);
        while (open-- > 0) sb.append(')');
        String str = sb.toString();
        P p = new P(str);
        double v = p.expr();
        if (p.i < str.length()) throw new RuntimeException();
        return v;
    }

    static class P {
        final String s;
        int i = 0;
        P(String s) { this.s = s; }

        double expr() {
            double v = term();
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == '+') { i++; v += term(); }
                else if (c == MINUS) { i++; v -= term(); }
                else break;
            }
            return v;
        }

        double term() {
            double v = unary();
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == TIMES) { i++; v *= unary(); }
                else if (c == DIV) { i++; v /= unary(); }
                else break;
            }
            return v;
        }

        double unary() {
            if (i < s.length()) {
                char c = s.charAt(i);
                if (c == MINUS) { i++; return -unary(); }
                if (c == '+') { i++; return unary(); }
            }
            return post();
        }

        double post() {
            double v = prim();
            while (i < s.length() && s.charAt(i) == '%') { i++; v /= 100; }
            return v;
        }

        double prim() {
            if (i >= s.length()) throw new RuntimeException();
            if (s.charAt(i) == '(') {
                i++;
                double v = expr();
                if (i < s.length() && s.charAt(i) == ')') i++;
                return v;
            }
            int st = i;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
            if (st == i) throw new RuntimeException();
            return Double.parseDouble(s.substring(st, i));
        }
    }
}
