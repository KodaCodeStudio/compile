package in.rozdo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int INK = 0xFF20362D;
    private static final int GREEN = 0xFF39745D;
    private static final int LIME = 0xFFD8F2A5;
    private static final int PAPER = 0xFFF5F5EF;
    private static final int MUTED = 0xFF758078;
    private static final int LINE = 0xFFE5E8E0;
    private static final int MAX_TASKS = 2;

    private android.content.SharedPreferences preferences;
    private LinearLayout page;
    private LinearLayout taskList;
    private TextView progressLabel;
    private TextView progressMessage;
    private ProgressBar progressBar;
    private TextView completedStat;
    private TextView streakStat;
    private ArrayList<Task> todayTasks;
    private String todayKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences("roz_do", MODE_PRIVATE);
        todayKey = dayKey(Calendar.getInstance());
        todayTasks = loadTasks(todayKey);
        buildScreen();
        render();
    }

    private void buildScreen() {
        Window window = getWindow();
        window.setStatusBarColor(PAPER);
        window.setNavigationBarColor(PAPER);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);
        scroll.setClipToPadding(false);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(20), dp(22), dp(34));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        if (Build.VERSION.SDK_INT >= 30) {
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                page.setPadding(dp(22), dp(16) + bars.top, dp(22), dp(28) + bars.bottom);
                return insets;
            });
        } else {
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                page.setPadding(dp(22), dp(16) + insets.getSystemWindowInsetTop(),
                        dp(22), dp(28) + insets.getSystemWindowInsetBottom());
                return insets;
            });
        }
        setContentView(scroll);

        LinearLayout brandRow = row();
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = text("✓", 22, INK, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(round(LIME, 14));
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout brandCopy = column();
        brandCopy.setPadding(dp(12), 0, 0, 0);
        brandCopy.addView(text("रोज़ दो", 18, INK, true));
        TextView tagline = text("छोटे कदम, हर दिन", 12, MUTED, false);
        brandCopy.addView(tagline);
        brandRow.addView(brandCopy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView limit = text("2 तक", 12, GREEN, true);
        limit.setPadding(dp(12), dp(8), dp(12), dp(8));
        limit.setBackground(round(0xFFE9F1E8, 30));
        brandRow.addView(limit);
        page.addView(brandRow);

        LinearLayout titleBlock = column();
        LinearLayout.LayoutParams titleSpace = params(-1, -2);
        titleSpace.topMargin = dp(30);
        titleBlock.addView(text("आज बस इतना।", 31, INK, true));
        TextView date = text(dateLabel(), 14, MUTED, false);
        LinearLayout.LayoutParams dateSpace = params(-1, -2);
        dateSpace.topMargin = dp(5);
        titleBlock.addView(date, dateSpace);
        page.addView(titleBlock, titleSpace);

        LinearLayout focus = column();
        focus.setPadding(dp(19), dp(18), dp(19), dp(18));
        focus.setBackground(round(INK, 22));
        LinearLayout.LayoutParams focusSpace = params(-1, -2);
        focusSpace.topMargin = dp(24);
        TextView focusCaption = text("आज का फोकस", 12, 0xFFB9C9BE, true);
        focus.addView(focusCaption);
        LinearLayout focusTop = row();
        focusTop.setGravity(Gravity.CENTER_VERTICAL);
        progressLabel = text("0 / 2 पूरे", 24, 0xFFFFFFFF, true);
        focusTop.addView(progressLabel, new LinearLayout.LayoutParams(0, -2, 1));
        TextView progressMark = text("आज", 12, LIME, true);
        progressMark.setPadding(dp(10), dp(6), dp(10), dp(6));
        progressMark.setBackground(round(0xFF304C3F, 24));
        focusTop.addView(progressMark);
        LinearLayout.LayoutParams focusTopSpace = params(-1, -2);
        focusTopSpace.topMargin = dp(12);
        focus.addView(focusTop, focusTopSpace);
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(LIME));
        progressBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF43584D));
        LinearLayout.LayoutParams barSpace = params(-1, dp(7));
        barSpace.topMargin = dp(13);
        focus.addView(progressBar, barSpace);
        progressMessage = text("एक या दो छोटे काम चुनो।", 13, 0xFFD1DAD3, false);
        LinearLayout.LayoutParams messageSpace = params(-1, -2);
        messageSpace.topMargin = dp(11);
        focus.addView(progressMessage, messageSpace);
        page.addView(focus, focusSpace);

        LinearLayout section = row();
        section.setGravity(Gravity.CENTER_VERTICAL);
        TextView tasksHeading = text("आज के काम", 20, INK, true);
        section.addView(tasksHeading, new LinearLayout.LayoutParams(0, -2, 1));
        section.addView(text("जो सच में हो सके।", 12, MUTED, false));
        LinearLayout.LayoutParams sectionSpace = params(-1, -2);
        sectionSpace.topMargin = dp(27);
        page.addView(section, sectionSpace);

        taskList = column();
        LinearLayout.LayoutParams listSpace = params(-1, -2);
        listSpace.topMargin = dp(13);
        page.addView(taskList, listSpace);

        LinearLayout wins = row();
        wins.setGravity(Gravity.CENTER_VERTICAL);
        wins.addView(text("छोटी जीतें", 20, INK, true), new LinearLayout.LayoutParams(0, -2, 1));
        wins.addView(text("तुम्हारी रफ़्तार", 12, MUTED, false));
        LinearLayout.LayoutParams winsSpace = params(-1, -2);
        winsSpace.topMargin = dp(28);
        page.addView(wins, winsSpace);

        LinearLayout stats = row();
        stats.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams statsSpace = params(-1, -2);
        statsSpace.topMargin = dp(13);
        completedStat = addStatCard(stats, "पूरे किए", "0", "कुल काम");
        streakStat = addStatCard(stats, "लगातार दिन", "0", "आज से आगे");
        page.addView(stats, statsSpace);

        TextView footer = text("एक काम पूरा करना भी प्रगति है।", 12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerSpace = params(-1, -2);
        footerSpace.topMargin = dp(23);
        page.addView(footer, footerSpace);
    }

    private void render() {
        String currentKey = dayKey(Calendar.getInstance());
        if (!todayKey.equals(currentKey)) {
            todayKey = currentKey;
            todayTasks = loadTasks(todayKey);
        }

        taskList.removeAllViews();
        int done = 0;
        for (Task task : todayTasks) if (task.done) done++;
        int shownTotal = todayTasks.isEmpty() ? MAX_TASKS : todayTasks.size();
        progressLabel.setText(done + " / " + shownTotal + " पूरे");
        progressBar.setProgress(todayTasks.isEmpty() ? 0 : done * 100 / todayTasks.size());
        if (todayTasks.isEmpty()) {
            progressMessage.setText("एक या दो छोटे काम चुनो।");
            addEmptyCard();
        } else if (done == todayTasks.size()) {
            progressMessage.setText(todayTasks.size() == 1 ? "आज का काम हो गया। शाबाश!" : "आज के दोनों काम हो गए। शाबाश!");
        } else {
            progressMessage.setText("धीरे-धीरे आगे बढ़ो — बस अगला काम।");
        }

        for (int i = 0; i < todayTasks.size(); i++) addTaskCard(i, todayTasks.get(i));
        if (todayTasks.size() < MAX_TASKS) addAddButton();
        int[] totals = calculateTotals();
        completedStat.setText(String.valueOf(totals[0]));
        streakStat.setText(String.valueOf(calculateStreak(totals[1] > 0)));
    }

    private void addEmptyCard() {
        LinearLayout empty = column();
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(18), dp(20), dp(18), dp(20));
        empty.setBackground(round(0xFFFFFFFF, 18));
        TextView icon = text("＋", 26, GREEN, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(round(0xFFE9F1E8, 15));
        empty.addView(icon, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView heading = text("पहला काम जोड़ो", 16, INK, true);
        LinearLayout.LayoutParams headingSpace = params(-1, -2);
        headingSpace.topMargin = dp(10);
        empty.addView(heading, headingSpace);
        TextView hint = text("छोटा रखो, ताकि आज पूरा हो सके।", 13, MUTED, false);
        LinearLayout.LayoutParams hintSpace = params(-1, -2);
        hintSpace.topMargin = dp(4);
        empty.addView(hint, hintSpace);
        empty.setOnClickListener(v -> showTaskDialog(-1));
        taskList.addView(empty, params(-1, -2));
    }

    private void addTaskCard(int index, Task task) {
        LinearLayout card = row();
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(round(0xFFFFFFFF, 17));
        LinearLayout.LayoutParams cardSpace = params(-1, -2);
        cardSpace.bottomMargin = dp(9);
        taskList.addView(card, cardSpace);

        TextView check = text(task.done ? "✓" : "", 17, task.done ? 0xFFFFFFFF : GREEN, true);
        check.setGravity(Gravity.CENTER);
        check.setBackground(round(task.done ? GREEN : 0xFFFFFFFF, 50));
        GradientDrawable checkBg = round(task.done ? GREEN : 0xFFFFFFFF, 50);
        checkBg.setStroke(dp(1), task.done ? GREEN : 0xFFD1D8D0);
        check.setBackground(checkBg);
        check.setContentDescription(task.done ? "काम पूरा है" : "काम पूरा करें");
        card.addView(check, new LinearLayout.LayoutParams(dp(28), dp(28)));

        LinearLayout labels = column();
        labels.setGravity(Gravity.CENTER_VERTICAL);
        labels.setPadding(dp(12), 0, dp(7), 0);
        TextView title = text(task.title, 15, task.done ? MUTED : INK, true);
        title.setMaxLines(2);
        if (task.done) title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        labels.addView(title);
        TextView state = text(task.done ? "पूरा हुआ" : "आज का छोटा कदम", 11, task.done ? GREEN : MUTED, false);
        LinearLayout.LayoutParams stateSpace = params(-1, -2);
        stateSpace.topMargin = dp(3);
        labels.addView(state, stateSpace);
        card.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));

        TextView more = text("···", 22, MUTED, true);
        more.setGravity(Gravity.CENTER);
        more.setContentDescription("काम बदलें या हटाएँ");
        card.addView(more, new LinearLayout.LayoutParams(dp(32), dp(38)));
        final int taskIndex = index;
        check.setOnClickListener(v -> toggleTask(taskIndex));
        card.setOnClickListener(v -> showTaskDialog(taskIndex));
        more.setOnClickListener(v -> showTaskDialog(taskIndex));
        card.setOnLongClickListener(v -> {
            showDeleteDialog(taskIndex);
            return true;
        });
    }

    private void addAddButton() {
        TextView button = text("＋   एक और काम जोड़ें", 14, GREEN, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable background = round(0x00000000, 16);
        background.setStroke(dp(1), 0xFFCFD9D0);
        button.setBackground(background);
        button.setOnClickListener(v -> showTaskDialog(-1));
        taskList.addView(button, params(-1, -2));
    }

    private void showTaskDialog(int index) {
        boolean editing = index >= 0;
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(16);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        input.setHint("जैसे: 10 मिनट टहलना");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        input.setPadding(dp(14), dp(13), dp(14), dp(13));
        input.setBackground(round(0xFFF3F5F0, 12));
        if (editing) input.setText(todayTasks.get(index).title);
        LinearLayout body = column();
        body.setPadding(dp(23), dp(3), dp(23), dp(4));
        body.addView(text("काम ऐसा रखो जो आज के दिन में समा जाए।", 13, MUTED, false));
        LinearLayout.LayoutParams inputSpace = params(-1, -2);
        inputSpace.topMargin = dp(14);
        body.addView(input, inputSpace);
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(editing ? "काम बदलें" : "आज का काम")
                .setView(body)
                .setNegativeButton("रहने दो", null)
                .setPositiveButton("सेव करें", null);
        if (editing) builder.setNeutralButton("हटाएँ", null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String value = input.getText().toString().trim();
                if (value.isEmpty()) {
                    input.setError("एक छोटा काम लिखें");
                    return;
                }
                if (editing) todayTasks.get(index).title = value;
                else if (todayTasks.size() < MAX_TASKS) todayTasks.add(new Task(value, false));
                saveTasks();
                dialog.dismiss();
                render();
            });
            if (editing) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                    todayTasks.remove(index);
                    saveTasks();
                    dialog.dismiss();
                    render();
                });
            }
        });
        dialog.show();
        input.requestFocus();
    }

    private void showDeleteDialog(int index) {
        new AlertDialog.Builder(this)
                .setTitle("काम हटाएँ?")
                .setMessage("“" + todayTasks.get(index).title + "” आज की सूची से हट जाएगा।")
                .setNegativeButton("रहने दो", null)
                .setPositiveButton("हटाएँ", (dialog, which) -> {
                    todayTasks.remove(index);
                    saveTasks();
                    render();
                })
                .show();
    }

    private void toggleTask(int index) {
        Task task = todayTasks.get(index);
        task.done = !task.done;
        saveTasks();
        render();
        if (task.done && todayTasks.size() == 1) {
            Toast.makeText(this, "काम पूरा — शाबाश!", Toast.LENGTH_SHORT).show();
        } else if (task.done) {
            boolean allDone = true;
            for (Task item : todayTasks) if (!item.done) allDone = false;
            if (allDone) Toast.makeText(this, "आज के दोनों काम पूरे — शाबाश!", Toast.LENGTH_SHORT).show();
        }
    }

    private int[] calculateTotals() {
        int completedTasks = 0;
        int completedDays = 0;
        Map<String, ?> all = preferences.getAll();
        for (Map.Entry<String, ?> entry : all.entrySet()) {
            if (!entry.getKey().startsWith("day_")) continue;
            ArrayList<Task> tasks = loadTasks(entry.getKey().substring(4));
            if (!tasks.isEmpty()) {
                boolean allDone = true;
                for (Task task : tasks) {
                    if (task.done) completedTasks++;
                    else allDone = false;
                }
                if (allDone) completedDays++;
            }
        }
        return new int[]{completedTasks, completedDays};
    }

    private int calculateStreak(boolean hasCompletedDay) {
        if (!hasCompletedDay) return 0;
        Set<String> completed = new HashSet<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            if (!entry.getKey().startsWith("day_")) continue;
            ArrayList<Task> tasks = loadTasks(entry.getKey().substring(4));
            if (tasks.isEmpty()) continue;
            boolean allDone = true;
            for (Task task : tasks) if (!task.done) allDone = false;
            if (allDone) completed.add(entry.getKey().substring(4));
        }
        Calendar cursor = Calendar.getInstance();
        if (!completed.contains(dayKey(cursor))) cursor.add(Calendar.DAY_OF_MONTH, -1);
        int streak = 0;
        while (completed.contains(dayKey(cursor))) {
            streak++;
            cursor.add(Calendar.DAY_OF_MONTH, -1);
        }
        return streak;
    }

    private ArrayList<Task> loadTasks(String key) {
        ArrayList<Task> result = new ArrayList<>();
        String raw = preferences.getString("day_" + key, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                String title = item.optString("title", "").trim();
                if (!title.isEmpty()) result.add(new Task(title, item.optBoolean("done", false)));
            }
        } catch (JSONException ignored) {
            preferences.edit().remove("day_" + key).apply();
        }
        return result;
    }

    private void saveTasks() {
        JSONArray array = new JSONArray();
        for (Task task : todayTasks) {
            JSONObject item = new JSONObject();
            try {
                item.put("title", task.title);
                item.put("done", task.done);
            } catch (JSONException ignored) {
                // Both values are supported JSON primitives.
            }
            array.put(item);
        }
        preferences.edit().putString("day_" + todayKey, array.toString()).apply();
    }

    private String dayKey(Calendar calendar) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.getTime());
    }

    private String dateLabel() {
        return new SimpleDateFormat("EEEE, d MMMM", new Locale("hi", "IN")).format(new Date());
    }

    private TextView addStatCard(LinearLayout parent, String label, String value, String note) {
        LinearLayout card = column();
        card.setPadding(dp(15), dp(15), dp(15), dp(15));
        card.setBackground(round(0xFFFFFFFF, 17));
        LinearLayout.LayoutParams cardSpace = new LinearLayout.LayoutParams(0, -2, 1);
        if (parent.getChildCount() > 0) cardSpace.leftMargin = dp(10);
        parent.addView(card, cardSpace);
        card.addView(text(label, 12, MUTED, true));
        TextView metric = text(value, 27, INK, true);
        LinearLayout.LayoutParams valueSpace = params(-1, -2);
        valueSpace.topMargin = dp(10);
        card.addView(metric, valueSpace);
        TextView caption = text(note, 11, MUTED, false);
        LinearLayout.LayoutParams noteSpace = params(-1, -2);
        noteSpace.topMargin = dp(2);
        card.addView(caption, noteSpace);
        return metric;
    }

    private LinearLayout row() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.HORIZONTAL);
        return view;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setIncludeFontPadding(true);
        return view;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width < 0 ? width : dp(width), height < 0 ? height : dp(height));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static class Task {
        String title;
        boolean done;

        Task(String title, boolean done) {
            this.title = title;
            this.done = done;
        }
    }
}
