package com.akenory.personalka.desk;

import android.app.Activity;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.SizeF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Рабочий стол для проверки виджетов (шаг 5.58): ставит виджеты «Персоналки» так же, как это делает экран телефона, и раз
 * в полсекунды пишет в `files/state.json`, что в них видно. Нажатия — настоящие, пальцем по экрану.
 *
 * <p>Что показать, говорит `page`: 1 — обычные, 2 — яркие, 3 — картинки из списка виджетов. `fold` — назвать приложению
 * четыре размера сразу, как это делает складной телефон. `loose` — оставить вокруг виджета поля: место меньше, чем
 * названо, так бывает на настоящих телефонах.
 */
public class Desk extends Activity {
    private static final String APP = "com.akenory.personalka";
    private static final int HOST = 558;

    /** Ряды стола: класс виджета, ширина и высота в dp. */
    private static final Object[][][] PAGES = {
        {
            {"WidgetLarge", 380, 372},
            {"WidgetMedium", 380, 168},
            {"WidgetSmallNow", 184, 168, "WidgetSmallMonth", 184, 168},
        },
        {
            {"BrightPool", 380, 146},
            {"BrightLane", 380, 146},
            {"BrightTyulya", 380, 146},
            {"BrightBonus", 184, 146, "BrightDay", 184, 146},
            {"BrightPayday", 184, 146},
        },
    };

    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Map<String, Cell> cells = new LinkedHashMap<>();
    private AppWidgetManager manager;
    private AppWidgetHost host;
    private SharedPreferences ids;
    private int page = 1;
    private boolean fold;
    private boolean loose;
    private String written = "";

    /** Место виджета: сама система рисует внутри [AppWidgetHostView], ошибку она показывает своим «не удалось загрузить». */
    private static class Cell extends AppWidgetHostView {
        int id;
        int w;
        int h;
        int updates;
        boolean broken;
        private final boolean loose;
        private Bitmap measured;
        private int light;

        Cell(Context context, boolean loose) {
            super(context);
            this.loose = loose;
        }

        /** Поля вокруг виджета экран телефона убирает сам, а после обновления приложения система ставит их снова. */
        @Override
        public void setAppWidget(int id, AppWidgetProviderInfo info) {
            super.setAppWidget(id, info);
            if (!loose) setPadding(0, 0, 0, 0);
        }

        /** Средняя яркость рисунка, 0–255; считается один раз на рисунок. */
        int light(Bitmap picture) {
            if (picture == measured) return light;
            Bitmap small = Bitmap.createScaledBitmap(picture.copy(Bitmap.Config.ARGB_8888, false), 16, 16, true);
            long sum = 0;
            for (int i = 0; i < 256; i++) sum += Math.round(255 * Color.luminance(small.getPixel(i % 16, i / 16)));
            measured = picture;
            light = (int) (sum / 256);
            return light;
        }

        @Override
        public void updateAppWidget(android.widget.RemoteViews views) {
            broken = false;
            if (views != null) updates++;
            super.updateAppWidget(views);
        }

        @Override
        protected View getErrorView() {
            broken = true;
            return super.getErrorView();
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        manager = AppWidgetManager.getInstance(this);
        ids = getSharedPreferences("ids", MODE_PRIVATE);
        host = new AppWidgetHost(getApplicationContext(), HOST) {
            @Override
            protected AppWidgetHostView onCreateView(Context context, int id, AppWidgetProviderInfo info) {
                return new Cell(context, loose);
            }
        };
        read(getIntent());
        build();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        read(intent);
        build();
    }

    private void read(Intent intent) {
        page = intent.getIntExtra("page", 1);
        fold = intent.getBooleanExtra("fold", false);
        loose = intent.getBooleanExtra("loose", false);
    }

    @Override
    protected void onStart() {
        super.onStart();
        host.startListening();
        clock.post(tick);
    }

    @Override
    protected void onStop() {
        clock.removeCallbacks(tick);
        host.stopListening();
        super.onStop();
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            write();
            clock.postDelayed(this, 500);
        }
    };

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private boolean night() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private void build() {
        cells.clear();
        LinearLayout desk = new LinearLayout(this);
        desk.setOrientation(LinearLayout.VERTICAL);
        desk.setGravity(Gravity.CENTER);
        // Обои: по ним видно, что углы виджета скруглены и под ними пусто.
        int[] wall = night() ? new int[] {0xFF1B2A41, 0xFF324A5F} : new int[] {0xFF9CC7D8, 0xFFF1D9B5};
        desk.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, wall));
        desk.setFitsSystemWindows(true);
        if (page == 3) {
            list(desk);
        } else {
            for (Object[] row : PAGES[page - 1]) {
                LinearLayout line = new LinearLayout(this);
                line.setGravity(Gravity.CENTER_HORIZONTAL);
                for (int i = 0; i < row.length; i += 3) line.addView(widget((String) row[i], (Integer) row[i + 1], (Integer) row[i + 2]));
                desk.addView(line);
            }
        }
        setContentView(desk);
    }

    private View widget(String name, int w, int h) {
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(dp(w), dp(h));
        place.setMargins(dp(6), dp(6), dp(6), dp(6));
        ComponentName provider = new ComponentName(APP, APP + ".android." + name);
        int id = ids.getInt(name, 0);
        if (id == 0 || manager.getAppWidgetInfo(id) == null) {
            id = host.allocateAppWidgetId();
            if (!manager.bindAppWidgetIdIfAllowed(id, provider, sizes(w, h))) {
                TextView no = new TextView(this);
                no.setText(name + ": не поставился");
                no.setLayoutParams(place);
                return no;
            }
            ids.edit().putInt(name, id).apply();
        }
        Cell cell = (Cell) host.createView(getApplicationContext(), id, manager.getAppWidgetInfo(id));
        cell.id = id;
        cell.w = w;
        cell.h = h;
        cell.setLayoutParams(place);
        manager.updateAppWidgetOptions(id, sizes(w, h));
        cells.put(name, cell);
        return cell;
    }

    /** Размеры — как их называет экран телефона: вертикально и боком; у складного — оба экрана. */
    private Bundle sizes(int w, int h) {
        Bundle options = new Bundle();
        float wide = w * 1.7f;
        float low = h * .62f;
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, Math.round(wide));
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, Math.round(low));
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h);
        if (Build.VERSION.SDK_INT >= 31) {
            ArrayList<SizeF> all = new ArrayList<>();
            all.add(new SizeF(w, h));
            all.add(new SizeF(wide, low));
            if (fold) {
                all.add(new SizeF(w * .86f, h * 1.12f));
                all.add(new SizeF(w * 1.35f, h * .9f));
            }
            options.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, all);
        }
        return options;
    }

    /** Список виджетов, как в окне «Виджеты» телефона: картинка, название, пояснение. */
    private void list(LinearLayout desk) {
        LinearLayout line = null;
        for (AppWidgetProviderInfo info : providers()) {
            if (line == null || line.getChildCount() == 2) {
                line = new LinearLayout(this);
                desk.addView(line);
            }
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(8), dp(4), dp(8), dp(4));
            ImageView picture = new ImageView(this);
            picture.setImageDrawable(info.loadPreviewImage(this, 0));
            item.addView(picture, new LinearLayout.LayoutParams(dp(180), dp(104)));
            TextView words = new TextView(this);
            words.setTextSize(11);
            words.setTextColor(night() ? Color.WHITE : Color.BLACK);
            words.setText(info.loadLabel(getPackageManager()) + (Build.VERSION.SDK_INT >= 31 ? "\n" + info.loadDescription(this) : ""));
            item.addView(words, new LinearLayout.LayoutParams(dp(180), dp(44)));
            line.addView(item);
        }
    }

    private List<AppWidgetProviderInfo> providers() {
        return manager.getInstalledProvidersForPackage(APP, null);
    }

    private void write() {
        try {
            JSONObject all = new JSONObject();
            JSONArray list = new JSONArray();
            for (Map.Entry<String, Cell> e : cells.entrySet()) list.put(describe(e.getKey(), e.getValue()));
            JSONArray kinds = new JSONArray();
            for (AppWidgetProviderInfo info : providers()) {
                Drawable picture = info.loadPreviewImage(this, 0);
                kinds.put(new JSONObject()
                    .put("name", info.provider.getShortClassName())
                    .put("label", info.loadLabel(getPackageManager()))
                    .put("picture", picture == null ? "" : picture.getIntrinsicWidth() + "x" + picture.getIntrinsicHeight()));
            }
            all.put("page", page).put("night", night()).put("fold", fold).put("loose", loose).put("cells", list).put("kinds", kinds);
            String text = all.toString();
            if (text.equals(written)) return;
            written = text;
            File next = new File(getFilesDir(), "state.new");
            try (FileOutputStream out = new FileOutputStream(next)) {
                out.write(all.put("at", SystemClock.elapsedRealtime()).toString().getBytes(StandardCharsets.UTF_8));
            }
            next.renameTo(new File(getFilesDir(), "state.json"));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private JSONObject describe(String name, Cell cell) throws Exception {
        JSONArray texts = new JSONArray();
        JSONArray places = new JSONArray();
        JSONArray taps = new JSONArray();
        Bitmap[] picture = {null};
        look(cell, texts, places, taps, picture);
        return new JSONObject()
            .put("name", name).put("id", cell.id).put("broken", cell.broken).put("updates", cell.updates).put("box", box(cell))
            .put("inner", cell.getChildCount() == 0 ? box(cell) : box(cell.getChildAt(0))).put("places", places)
            .put("picture", picture[0] == null ? "" : picture[0].getWidth() + "x" + picture[0].getHeight())
            .put("light", picture[0] == null ? 0 : cell.light(picture[0])).put("texts", texts).put("taps", taps);
    }

    /** Новый вид — рисунок во весь виджет и надписи поверх; у прежнего такого рисунка нет. */
    private void look(View view, JSONArray texts, JSONArray places, JSONArray taps, Bitmap[] picture) throws Exception {
        if (view.getVisibility() != View.VISIBLE) return;
        if (view.isClickable()) taps.put(new JSONObject().put("label", String.valueOf(view.getContentDescription())).put("box", box(view)));
        if (view instanceof TextView && ((TextView) view).getText().length() > 0) {
            texts.put(((TextView) view).getText().toString());
            places.put(box(view));
        }
        if (view instanceof ImageView && ((ImageView) view).getDrawable() instanceof BitmapDrawable) {
            BitmapDrawable d = (BitmapDrawable) ((ImageView) view).getDrawable();
            boolean whole = view.getWidth() >= ((View) view.getParent()).getWidth() - 2 && view.getHeight() >= ((View) view.getParent()).getHeight() - 2;
            if (whole && picture[0] == null) picture[0] = d.getBitmap();
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) look(((ViewGroup) view).getChildAt(i), texts, places, taps, picture);
        }
    }

    private static JSONArray box(View view) {
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        return new JSONArray().put(at[0]).put(at[1]).put(at[0] + view.getWidth()).put(at[1] + view.getHeight());
    }
}
