package com.orient.store;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Orient Shopping List: a simple offline shopping list.
 * No account, no network use, no ads, no permissions.
 * All items stay on this phone only.
 */
public class MainActivity extends Activity {
    private static final int TEAL = Color.rgb(8, 105, 92);
    private static final int TEAL_DARK = Color.rgb(5, 74, 66);
    private static final int ORANGE = Color.rgb(242, 140, 40);
    private static final int CREAM = Color.rgb(250, 246, 238);
    private static final int INK = Color.rgb(31, 41, 39);
    private static final int MUTED = Color.rgb(96, 110, 106);
    private static final String[] CATEGORIES = {"Food", "Home", "Personal", "Other"};

    private SharedPreferences prefs;
    private List<Item> items = new ArrayList<>();
    private boolean arabic;
    private String screen = "home"; // home | edit | about
    private Item editing; // null means adding a new item
    private String search = "";
    private long lastBackAt = 0;

    // Form state
    private EditText nameInput;
    private EditText noteInput;
    private TextView qtyLabel;
    private int formQty = 1;
    private String formCategory = "Food";
    private LinearLayout categoryRow;

    private String t(String en, String ar) { return arabic ? ar : en; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("shopping", MODE_PRIVATE);
        arabic = prefs.getBoolean("arabic", Locale.getDefault().getLanguage().equals("ar"));
        items = ItemCodec.decode(prefs.getString("items", ""));
        getWindow().setStatusBarColor(TEAL_DARK);
        showHome();
        if (!prefs.getBoolean("seen_intro", false)) {
            prefs.edit().putBoolean("seen_intro", true).apply();
            new AlertDialog.Builder(this)
                    .setTitle(t("How it works", "كيف يعمل التطبيق"))
                    .setMessage(t("1. Tap Add and write what you need.\n"
                                    + "2. At the shop, tick each item when you buy it.\n"
                                    + "3. Every item has clear Edit and Delete buttons, so you can change or remove it any time.\n\n"
                                    + "Your list stays on this phone only. It works without internet.",
                            "1. اضغط إضافة واكتب ما تحتاجه.\n"
                                    + "2. في المتجر، ضع علامة على كل غرض تشتريه.\n"
                                    + "3. كل غرض له زرا تعديل وحذف واضحان، فتستطيع تغييره أو حذفه في أي وقت.\n\n"
                                    + "قائمتك تبقى على هذا الهاتف فقط، وتعمل دون إنترنت."))
                    .setPositiveButton(t("Start", "ابدأ"), null)
                    .show();
        }
    }

    private void save() {
        prefs.edit().putString("items", ItemCodec.encode(items)).apply();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private Button button(String s, int bg, int fg) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(16);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(rounded(bg, 14));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        return b;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams matchWrap(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        return p;
    }

    /** Page shell: gradient header, scrolling body, slim bottom bar. */
    private void setPage(String title, String subtitle, View body) {
        LinearLayout root = column();
        root.setBackgroundColor(CREAM);
        root.setLayoutDirection(arabic ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        LinearLayout header = column();
        GradientDrawable grad = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{TEAL_DARK, TEAL});
        header.setBackground(grad);
        header.setPadding(dp(20), dp(44), dp(20), dp(18));
        LinearLayout titleRow = row();
        TextView titleView = text(title, 26, Color.WHITE, true);
        titleRow.addView(titleView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button lang = button(arabic ? "English" : "العربية", Color.WHITE, TEAL_DARK);
        lang.setTextSize(14);
        lang.setOnClickListener(v -> {
            arabic = !arabic;
            prefs.edit().putBoolean("arabic", arabic).apply();
            if (screen.equals("edit")) showEdit(editing);
            else if (screen.equals("about")) showAbout();
            else showHome();
        });
        titleRow.addView(lang);
        header.addView(titleRow);
        if (subtitle != null) {
            TextView sub = text(subtitle, 15, Color.rgb(205, 235, 228), false);
            sub.setPadding(0, dp(4), 0, 0);
            header.addView(sub);
        }
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout bodyWrap = column();
        bodyWrap.setPadding(dp(16), dp(16), dp(16), dp(20));
        bodyWrap.addView(body);
        scroll.addView(bodyWrap);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = row();
        bar.setBackgroundColor(Color.WHITE);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bar.addView(navButton(t("My list", "قائمتي"), screen.equals("home"), v -> showHome()),
                new LinearLayout.LayoutParams(0, dp(52), 1));
        bar.addView(navButton(t("+ Add", "+ إضافة"), screen.equals("edit"), v -> showEdit(null)),
                new LinearLayout.LayoutParams(0, dp(52), 1));
        bar.addView(navButton(t("About", "حول التطبيق"), screen.equals("about"), v -> showAbout()),
                new LinearLayout.LayoutParams(0, dp(52), 1));
        root.addView(bar);
        setContentView(root);
    }

    private Button navButton(String label, boolean active, View.OnClickListener click) {
        Button b = button(label, active ? TEAL : Color.WHITE, active ? Color.WHITE : TEAL_DARK);
        b.setTextSize(15);
        b.setOnClickListener(click);
        return b;
    }

    private String categoryLabel(String c) {
        switch (c) {
            case "Food": return t("Food", "طعام");
            case "Home": return t("Home", "المنزل");
            case "Personal": return t("Personal", "شخصي");
            default: return t("Other", "أخرى");
        }
    }

    private int categoryColor(String c) {
        switch (c) {
            case "Food": return Color.rgb(22, 143, 90);
            case "Home": return Color.rgb(37, 99, 180);
            case "Personal": return Color.rgb(160, 84, 180);
            default: return Color.rgb(120, 120, 120);
        }
    }

    private void showHome() {
        screen = "home";
        editing = null;
        LinearLayout body = column();

        int bought = 0;
        for (Item it : items) if (it.done) bought++;
        TextView progressText = text(items.isEmpty()
                        ? t("Your list is empty. Add your first item.", "قائمتك فارغة. أضف أول غرض.")
                        : bought + " " + t("of", "من") + " " + items.size() + " " + t("bought", "تم شراؤه"),
                17, INK, true);
        body.addView(progressText);
        if (!items.isEmpty()) {
            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(items.size());
            bar.setProgress(bought);
            body.addView(bar, matchWrap(8));
        }

        EditText searchBox = new EditText(this);
        searchBox.setHint(t("Search in your list", "ابحث في قائمتك"));
        searchBox.setText(search);
        searchBox.setTextSize(16);
        searchBox.setBackground(rounded(Color.WHITE, 14));
        searchBox.setPadding(dp(16), dp(12), dp(16), dp(12));
        searchBox.setSingleLine(true);
        body.addView(searchBox, matchWrap(14));
        // Rebuild list only, keeping focus in the search box.
        LinearLayout listWrap = column();
        body.addView(listWrap, matchWrap(6));
        buildList(listWrap);
        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                search = s.toString();
                buildList(listWrap);
            }
            public void afterTextChanged(Editable s) { }
        });

        Button add = button(t("+ Add an item", "+ أضف غرضًا"), ORANGE, Color.WHITE);
        add.setTextSize(18);
        add.setOnClickListener(v -> showEdit(null));
        body.addView(add, matchWrap(16));

        if (bought > 0) {
            Button clear = button(t("Remove bought items", "احذف الأغراض المشتراة"), Color.WHITE, TEAL_DARK);
            clear.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle(t("Remove bought items?", "حذف الأغراض المشتراة؟"))
                    .setMessage(t("Only the ticked items will be removed. The rest stays.",
                            "ستُحذف الأغراض المعلّمة فقط، ويبقى الباقي."))
                    .setPositiveButton(t("Remove", "احذف"), (d, w) -> {
                        items.removeIf(it -> it.done);
                        save();
                        showHome();
                    })
                    .setNegativeButton(t("Cancel", "إلغاء"), null)
                    .show());
            body.addView(clear, matchWrap(10));
        }

        setPage(t("Orient Shopping List", "قائمة التسوق"),
                t("Simple list. Works without internet.", "قائمة بسيطة. تعمل دون إنترنت."), body);
    }

    private void buildList(LinearLayout listWrap) {
        listWrap.removeAllViews();
        String q = search.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (Item it : ItemCodec.sorted(items)) {
            if (!q.isEmpty() && !it.name.toLowerCase(Locale.ROOT).contains(q)) continue;
            shown++;
            listWrap.addView(itemCard(it), matchWrap(10));
        }
        if (shown == 0) {
            TextView empty = text(items.isEmpty()
                            ? t("Nothing here yet.\nTap a quick idea below, or tap Add.",
                                "لا شيء هنا بعد.\nاضغط فكرة سريعة بالأسفل، أو اضغط إضافة.")
                            : t("No item matches your search.", "لا يوجد غرض يطابق بحثك."),
                    16, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(24), dp(12), dp(12));
            listWrap.addView(empty);
            if (items.isEmpty()) listWrap.addView(quickIdeas(), matchWrap(8));
        }
    }

    private View quickIdeas() {
        LinearLayout wrap = column();
        wrap.addView(text(t("Quick ideas, tap to add:", "أفكار سريعة، اضغط للإضافة:"), 15, MUTED, true));
        String[][] ideas = {{"Milk", "حليب"}, {"Bread", "خبز"}, {"Eggs", "بيض"},
                {"Rice", "أرز"}, {"Tea", "شاي"}, {"Soap", "صابون"}};
        LinearLayout r = null;
        for (int i = 0; i < ideas.length; i++) {
            if (i % 3 == 0) {
                r = row();
                wrap.addView(r, matchWrap(8));
            }
            String name = t(ideas[i][0], ideas[i][1]);
            Button chip = button(name, Color.WHITE, TEAL_DARK);
            chip.setTextSize(15);
            chip.setOnClickListener(v -> {
                items.add(new Item(System.currentTimeMillis(), name, 1, "Food", "", false));
                save();
                showHome();
                Toast.makeText(this, t("Added: ", "تمت إضافة: ") + name, Toast.LENGTH_SHORT).show();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            p.setMarginEnd(dp(8));
            r.addView(chip, p);
        }
        return wrap;
    }

    private View itemCard(Item it) {
        LinearLayout card = column();
        card.setBackground(rounded(Color.WHITE, 16));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setElevation(dp(2));

        LinearLayout top = row();
        CheckBox check = new CheckBox(this);
        check.setChecked(it.done);
        check.setScaleX(1.25f);
        check.setScaleY(1.25f);
        check.setOnCheckedChangeListener((v, checked) -> {
            it.done = checked;
            save();
            showHome();
        });
        top.addView(check);
        LinearLayout texts = column();
        TextView name = text(it.name, 19, it.done ? MUTED : INK, true);
        if (it.done) name.setPaintFlags(name.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
        texts.addView(name);
        String detail = t("Quantity", "الكمية") + ": " + it.qty + "  •  " + categoryLabel(it.category)
                + (it.note.isEmpty() ? "" : "  •  " + it.note);
        texts.addView(text(detail, 14, MUTED, false));
        top.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView dot = text("●", 18, categoryColor(it.category), true);
        top.addView(dot);
        card.addView(top);

        LinearLayout actions = row();
        actions.setPadding(0, dp(8), 0, 0);
        Button edit = button(t("Edit", "تعديل"), Color.rgb(232, 244, 241), TEAL_DARK);
        edit.setOnClickListener(v -> showEdit(it));
        Button delete = button(t("Delete", "حذف"), Color.rgb(252, 235, 235), Color.rgb(176, 42, 42));
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(t("Delete this item?", "حذف هذا الغرض؟"))
                .setMessage(it.name)
                .setPositiveButton(t("Delete", "حذف"), (d, w) -> {
                    items.remove(it);
                    save();
                    showHome();
                })
                .setNegativeButton(t("Cancel", "إلغاء"), null)
                .show());
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        half.setMarginEnd(dp(8));
        actions.addView(edit, half);
        actions.addView(delete, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        card.addView(actions);
        return card;
    }

    private void showEdit(Item item) {
        screen = "edit";
        editing = item;
        formQty = item == null ? 1 : item.qty;
        formCategory = item == null ? "Food" : item.category;
        LinearLayout body = column();

        body.addView(text("1. " + t("What do you need?", "ماذا تحتاج؟"), 19, INK, true));
        nameInput = new EditText(this);
        nameInput.setHint(t("For example: Milk", "مثال: حليب"));
        nameInput.setText(item == null ? "" : item.name);
        nameInput.setTextSize(18);
        nameInput.setBackground(rounded(Color.WHITE, 14));
        nameInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        nameInput.setSingleLine(true);
        body.addView(nameInput, matchWrap(10));

        body.addView(text("2. " + t("How many?", "كم العدد؟"), 19, INK, true), matchWrap(22));
        LinearLayout qtyRow = row();
        Button minus = button("−", Color.WHITE, TEAL_DARK);
        minus.setTextSize(22);
        qtyLabel = text(String.valueOf(formQty), 24, INK, true);
        qtyLabel.setGravity(Gravity.CENTER);
        Button plus = button("+", TEAL, Color.WHITE);
        plus.setTextSize(22);
        minus.setOnClickListener(v -> { formQty = Math.max(1, formQty - 1); qtyLabel.setText(String.valueOf(formQty)); });
        plus.setOnClickListener(v -> { formQty = Math.min(999, formQty + 1); qtyLabel.setText(String.valueOf(formQty)); });
        qtyRow.addView(minus, new LinearLayout.LayoutParams(dp(72), dp(56)));
        qtyRow.addView(qtyLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        qtyRow.addView(plus, new LinearLayout.LayoutParams(dp(72), dp(56)));
        body.addView(qtyRow, matchWrap(10));

        body.addView(text("3. " + t("Which kind is it?", "ما نوعه؟"), 19, INK, true), matchWrap(22));
        categoryRow = row();
        buildCategoryRow();
        body.addView(categoryRow, matchWrap(10));

        body.addView(text("4. " + t("Note (you can leave it empty)", "ملاحظة (يمكنك تركها فارغة)"), 19, INK, true), matchWrap(22));
        noteInput = new EditText(this);
        noteInput.setHint(t("For example: low fat", "مثال: قليل الدسم"));
        noteInput.setText(item == null ? "" : item.note);
        noteInput.setTextSize(17);
        noteInput.setBackground(rounded(Color.WHITE, 14));
        noteInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        noteInput.setSingleLine(true);
        body.addView(noteInput, matchWrap(10));

        Button saveBtn = button(item == null ? t("Save item", "احفظ الغرض") : t("Save changes", "احفظ التعديل"),
                ORANGE, Color.WHITE);
        saveBtn.setTextSize(18);
        saveBtn.setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, t("Write the item name first.", "اكتب اسم الغرض أولًا."), Toast.LENGTH_SHORT).show();
                nameInput.requestFocus();
                return;
            }
            if (editing == null) {
                items.add(new Item(System.currentTimeMillis(), name, formQty, formCategory,
                        noteInput.getText().toString().trim(), false));
            } else {
                editing.name = name;
                editing.qty = formQty;
                editing.category = formCategory;
                editing.note = noteInput.getText().toString().trim();
            }
            save();
            showHome();
            Toast.makeText(this, t("Saved: ", "تم الحفظ: ") + name, Toast.LENGTH_SHORT).show();
        });
        body.addView(saveBtn, matchWrap(26));

        Button cancel = button(t("Cancel", "إلغاء"), Color.WHITE, TEAL_DARK);
        cancel.setOnClickListener(v -> showHome());
        body.addView(cancel, matchWrap(10));

        setPage(item == null ? t("Add an item", "إضافة غرض") : t("Edit item", "تعديل الغرض"),
                t("One step at a time.", "خطوة واحدة في كل مرة."), body);
    }

    private void buildCategoryRow() {
        categoryRow.removeAllViews();
        for (String c : CATEGORIES) {
            boolean active = c.equals(formCategory);
            Button chip = button(categoryLabel(c), active ? TEAL : Color.WHITE, active ? Color.WHITE : TEAL_DARK);
            chip.setTextSize(14);
            chip.setOnClickListener(v -> { formCategory = c; buildCategoryRow(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            p.setMarginEnd(dp(6));
            categoryRow.addView(chip, p);
        }
    }

    private void showAbout() {
        screen = "about";
        LinearLayout body = column();
        TextView about = text(t("Orient Shopping List helps you write what you need, then tick each item while you shop.\n\n"
                        + "Your list is saved on this phone only. The app works without internet and needs no account. "
                        + "You can edit or delete any item at any time with the clear Edit and Delete buttons.",
                "قائمة التسوق تساعدك على كتابة ما تحتاجه، ثم وضع علامة على كل غرض أثناء التسوق.\n\n"
                        + "قائمتك محفوظة على هذا الهاتف فقط. يعمل التطبيق دون إنترنت ودون حساب. "
                        + "يمكنك تعديل أو حذف أي غرض في أي وقت بزرّي تعديل وحذف الواضحين."), 17, INK, false);
        about.setLineSpacing(dp(4), 1.15f);
        body.addView(about);

        Button privacy = button(t("Privacy policy", "سياسة الخصوصية"), TEAL, Color.WHITE);
        privacy.setOnClickListener(v -> openUrl("https://roidnet.com/links/app-privacy.html"));
        body.addView(privacy, matchWrap(24));

        Button terms = button(t("Terms of use", "شروط الاستخدام"), Color.WHITE, TEAL_DARK);
        terms.setOnClickListener(v -> openUrl("https://roidnet.com/links/app-terms.html"));
        body.addView(terms, matchWrap(10));

        Button support = button(t("Email support", "راسل الدعم"), Color.WHITE, TEAL_DARK);
        support.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:info@roidnet.com"));
            i.putExtra(Intent.EXTRA_SUBJECT, "Orient Shopping List");
            try { startActivity(i); } catch (Exception e) {
                Toast.makeText(this, "info@roidnet.com", Toast.LENGTH_LONG).show();
            }
        });
        body.addView(support, matchWrap(10));

        TextView version = text(t("Version", "الإصدار") + " 2.0.0", 14, MUTED, false);
        version.setGravity(Gravity.CENTER);
        body.addView(version, matchWrap(24));

        setPage(t("About", "حول التطبيق"), null, body);
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { Toast.makeText(this, url, Toast.LENGTH_LONG).show(); }
    }

    @Override
    public void onBackPressed() {
        if (!screen.equals("home")) {
            showHome();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackAt <= 2000) {
            super.onBackPressed();
        } else {
            lastBackAt = now;
            Toast.makeText(this, "Press back again to exit • اضغط مرة ثانية للخروج", Toast.LENGTH_SHORT).show();
        }
    }
}
