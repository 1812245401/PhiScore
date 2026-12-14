package com.phigros.scoreeditor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import org.w3c.dom.Document;

import java.io.File;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(243, 246, 251);
    private static final int SURFACE = Color.argb(224, 255, 255, 255);
    private static final int SURFACE_HIGH = Color.argb(178, 245, 248, 253);
    private static final int TRACK = Color.argb(145, 233, 239, 248);
    private static final int STROKE = Color.argb(115, 116, 132, 158);
    private static final int TEXT = Color.rgb(17, 22, 37);
    private static final int TEXT_MUTED = Color.rgb(103, 111, 128);
    private static final int ACCENT = Color.rgb(10, 132, 255);
    private static final int ACCENT_SECONDARY = Color.rgb(85, 105, 255);
    private static final int ACCENT_DARK = Color.argb(220, 230, 243, 255);
    private static final int SUCCESS = Color.rgb(52, 199, 89);
    private static final int SUCCESS_SOFT = Color.argb(215, 234, 248, 238);
    private static final int WARNING = Color.rgb(255, 149, 0);
    private static final int WARNING_SOFT = Color.argb(220, 255, 244, 229);
    private static final int DANGER = Color.rgb(255, 59, 48);
    private static final int DANGER_SOFT = Color.argb(220, 255, 235, 233);
    private static final int PRESSED = Color.argb(125, 222, 232, 246);

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean busy = new AtomicBoolean(false);

    private RootManager rootManager;
    private PhigrosStore store;
    private ChartCatalog chartCatalog;
    private Document loadedDocument;
    private final List<ScoreRecord> allRecords = new ArrayList<>();
    private final List<ScoreRecord> visibleRecords = new ArrayList<>();

    private LinearLayout root;
    private LinearLayout content;
    private TextView rootBadge;
    private View refreshButton;
    private ProgressBar progress;
    private View[] tabs;
    private View tabIndicator;
    private View scorePage;
    private View backupPage;
    private View aboutPage;
    private TextView scoreCount;
    private TextView summaryHint;
    private TextView listEmpty;
    private EditText searchInput;
    private LinearLayout filterRow;
    private ScoreAdapter scoreAdapter;
    private BackupAdapter backupAdapter;
    private ListView scoreList;
    private ListView backupList;
    private TextView backupEmpty;

    private String activeDifficulty = "全部";
    private String chartCatalogError;
    private String rootState = "checking";
    private boolean gameRunning;
    private int currentTab = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        rootManager = new RootManager(this);
        store = new PhigrosStore();
        configureWindow();
        buildInterface();
        configureSystemBarAppearance();
        selectTab(0);
        refreshAll(false);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private void configureWindow() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            window.setNavigationBarDividerColor(Color.TRANSPARENT);
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
        } else {
            window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            );
        }
    }

    private void configureSystemBarAppearance() {
        Window window = getWindow();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getDecorView().getWindowInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                );
            }
        } else {
            window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            );
        }
    }

    private void buildInterface() {
        FrameLayout windowShell = new FrameLayout(this);
        windowShell.setBackgroundColor(BG);
        windowShell.addView(new LiquidBackdropView(this), match());

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.TRANSPARENT);
        windowShell.addView(root, match());
        setContentView(windowShell);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(0, bars.top, 0, bars.bottom);
            } else {
                view.setPadding(
                    0,
                    insets.getSystemWindowInsetTop(),
                    0,
                    insets.getSystemWindowInsetBottom()
                );
            }
            return insets;
        });
        root.requestApplyInsets();

        root.addView(buildHeader(), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(108)
        ));
        root.addView(buildTabs(), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(62)
        ));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        );
        contentParams.setMargins(dp(20), 0, dp(20), dp(8));
        root.addView(content, contentParams);

        scorePage = buildScorePage();
        backupPage = buildBackupPage();
        aboutPage = buildAboutPage();
        content.addView(scorePage, match());
        content.addView(backupPage, match());
        content.addView(aboutPage, match());
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(24), dp(16), dp(20), dp(7));
        header.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleStack = new LinearLayout(this);
        titleStack.setOrientation(LinearLayout.VERTICAL);
        TextView kicker = text("PHISCORE  ·  LOCAL SCORE", 10, ACCENT, Typeface.BOLD, Gravity.START);
        kicker.setLetterSpacing(0.14f);
        kicker.setSingleLine(true);
        titleStack.addView(kicker, fullWidth());
        TextView title = text("本地成绩", 30, TEXT, Typeface.BOLD, Gravity.START);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, dp(2), 0, 0);
        titleStack.addView(title, fullWidth());
        titleRow.addView(titleStack, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout refreshFrame = new FrameLayout(this);
        refreshFrame.setBackground(selectable(glass(16, 178), liquidPressed(16)));
        refreshFrame.setElevation(dp(5));
        refreshButton = text("↻", 25, TEXT, Typeface.NORMAL, Gravity.CENTER);
        refreshButton.setPadding(0, 0, 0, dp(2));
        refreshButton.setContentDescription("刷新成绩");
        refreshButton.setOnClickListener(view -> refreshAll(false));
        refreshFrame.addView(refreshButton, match());
        attachPressAnimation(refreshFrame);
        titleRow.addView(refreshFrame, size(dp(48), dp(48)));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
        progress.setIndeterminateTintList(ColorStateList.valueOf(ACCENT));
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER);
        progress.setVisibility(View.GONE);
        refreshFrame.addView(progress, progressParams);

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(0, dp(7), 0, 0);
        TextView subtitle = text("安全编辑 · 自动备份 · 仅本机处理", 12, TEXT_MUTED, Typeface.NORMAL, Gravity.START);
        subtitle.setSingleLine(true);
        metaRow.addView(subtitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rootBadge = text("权限检查中", 11, WARNING, Typeface.BOLD, Gravity.CENTER);
        rootBadge.setSingleLine(true);
        rootBadge.setPadding(dp(10), dp(5), dp(10), dp(5));
        rootBadge.setBackground(softGlassPill(WARNING_SOFT));
        metaRow.addView(rootBadge, wrap());
        header.addView(titleRow, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        header.addView(metaRow, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        return header;
    }

    private View buildTabs() {
        LinearLayout outer = new LinearLayout(this);
        outer.setPadding(dp(20), dp(4), dp(20), dp(10));
        FrameLayout segmented = new FrameLayout(this);
        segmented.setPadding(0, 0, 0, 0);
        segmented.setBackground(glass(17, 98));
        segmented.setElevation(dp(6));

        LinearLayout tabsRow = new LinearLayout(this);
        tabsRow.setPadding(dp(4), dp(4), dp(4), dp(4));
        tabsRow.setBackgroundColor(Color.TRANSPARENT);
        // The glass indicator is elevated for depth. Keep the text row above it so
        // the selected label is never covered by the indicator's white surface.
        tabsRow.setElevation(dp(4));
        tabIndicator = new View(this);
        tabIndicator.setBackground(glass(13, 238));
        tabIndicator.setElevation(dp(3));
        segmented.addView(tabIndicator, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));

        String[] labels = {"成绩单", "备份恢复", "使用说明"};
        tabs = new View[labels.length];
        for (int index = 0; index < labels.length; index++) {
            final int selectedIndex = index;
            TextView tab = text(labels[index], 14, TEXT_MUTED, Typeface.BOLD, Gravity.CENTER);
            tab.setGravity(Gravity.CENTER);
            tab.setClickable(true);
            tab.setBackground(null);
            tab.setOnClickListener(view -> {
                if (busy.get()) {
                    toast("请等待当前操作完成");
                    return;
                }
                selectTab(selectedIndex);
            });
            tabsRow.addView(tab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            tabs[index] = tab;
        }
        segmented.addView(tabsRow, match());
        outer.addView(segmented, match());
        return outer;
    }

    private View buildScorePage() {
        LinearLayout page = pageContainer();

        LinearLayout summary = card();
        summary.setPadding(dp(20), dp(17), dp(20), dp(16));
        LinearLayout summaryTitleRow = new LinearLayout(this);
        summaryTitleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text("成绩单", 20, TEXT, Typeface.BOLD, Gravity.START);
        summaryTitleRow.addView(heading, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        scoreCount = text("正在读取", 13, ACCENT, Typeface.BOLD, Gravity.CENTER);
        scoreCount.setSingleLine(true);
        scoreCount.setPadding(dp(10), dp(5), dp(10), dp(5));
        scoreCount.setBackground(softGlassPill(ACCENT_DARK));
        summaryTitleRow.addView(scoreCount, wrap());
        summary.addView(summaryTitleRow, fullWidth());
        summaryHint = text(
            "点按成绩即可修改，写入前会自动备份。\n难度：EZ · HD · IN · AT · Legacy",
            12,
            TEXT_MUTED,
            Typeface.NORMAL,
            Gravity.START
        );
        summaryHint.setLineSpacing(dp(3), 1f);
        summaryHint.setPadding(0, dp(8), 0, 0);
        summary.addView(summaryHint, fullWidth());
        page.addView(summary, bottomMargin(dp(11)));

        FrameLayout searchShell = new FrameLayout(this);
        searchShell.setBackground(selectable(glass(14, 154), liquidPressed(14)));
        searchShell.setElevation(dp(4));
        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(15);
        searchInput.setTextColor(TEXT);
        searchInput.setHintTextColor(TEXT_MUTED);
        searchInput.setHint("搜索歌名、作者或难度");
        searchInput.setPadding(dp(45), 0, dp(15), 0);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setIncludeFontPadding(false);
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT);
        searchInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        searchInput.setOnFocusChangeListener((view, hasFocus) -> {
            searchShell.setBackground(hasFocus
                ? glassActive(14)
                : selectable(glass(14, 154), liquidPressed(14)));
            searchShell.animate()
                .scaleX(hasFocus ? 1.002f : 1f)
                .scaleY(hasFocus ? 1.002f : 1f)
                .setDuration(180)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                applyFilters();
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
        searchShell.addView(searchInput, match());
        ImageView searchIcon = new ImageView(this);
        searchIcon.setImageResource(R.drawable.ic_search_glass);
        searchIcon.setImageTintList(ColorStateList.valueOf(TEXT_MUTED));
        searchIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams searchIconParams = new FrameLayout.LayoutParams(
            dp(20),
            dp(20),
            Gravity.START | Gravity.CENTER_VERTICAL
        );
        searchIconParams.leftMargin = dp(16);
        searchShell.addView(searchIcon, searchIconParams);
        page.addView(searchShell, fixedHeight(dp(48), bottomMargin(dp(10))));

        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        filterScroll.setClipToPadding(false);
        filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterScroll.addView(filterRow, wrap());
        page.addView(filterScroll, fixedHeight(dp(40), bottomMargin(dp(9))));
        rebuildDifficultyFilters();

        FrameLayout listFrame = new FrameLayout(this);
        listFrame.setBackground(glass(20, 202));
        listFrame.setClipToOutline(true);
        listFrame.setElevation(dp(7));
        scoreList = new ListView(this);
        scoreList.setDivider(new InsetDrawable(
            new ColorDrawable(Color.argb(78, 118, 130, 150)),
            dp(17),
            0,
            dp(17),
            0
        ));
        scoreList.setDividerHeight(dp(1));
        scoreList.setClipToPadding(false);
        scoreList.setPadding(0, dp(5), 0, dp(7));
        scoreList.setVerticalScrollBarEnabled(false);
        scoreList.setFastScrollEnabled(false);
        scoreList.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scoreList.setSelector(android.R.color.transparent);
        scoreList.setBackgroundColor(Color.TRANSPARENT);
        scoreList.setCacheColorHint(Color.TRANSPARENT);
        scoreAdapter = new ScoreAdapter();
        scoreList.setAdapter(scoreAdapter);
        scoreList.setOnItemClickListener((parent, view, position, id) ->
            showEditDialog(visibleRecords.get(position))
        );
        listFrame.addView(scoreList, match());
        listEmpty = text("正在读取本地成绩", 14, TEXT_MUTED, Typeface.NORMAL, Gravity.CENTER);
        listEmpty.setLineSpacing(dp(4), 1f);
        listEmpty.setVisibility(View.GONE);
        listFrame.addView(listEmpty, match());
        page.addView(listFrame, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ));
        return page;
    }

    private View buildBackupPage() {
        LinearLayout page = pageContainer();
        LinearLayout header = card();
        header.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView title = text("成绩备份与恢复", 20, TEXT, Typeface.BOLD, Gravity.START);
        header.addView(title, fullWidth());
        TextView description = text(
            "每次修改前都会自动备份。恢复旧备份前，还会先把当前成绩备份一次，防止误操作。",
            12,
            TEXT_MUTED,
            Typeface.NORMAL,
            Gravity.START
        );
        description.setLineSpacing(dp(3), 1f);
        description.setPadding(0, dp(7), 0, dp(14));
        header.addView(description, fullWidth());
        Button createBackup = actionButton("现在备份一次", ACCENT, Color.WHITE);
        createBackup.setOnClickListener(view -> createManualBackup());
        header.addView(createBackup, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(48)
        ));
        page.addView(header, bottomMargin(dp(11)));

        FrameLayout listFrame = new FrameLayout(this);
        listFrame.setBackground(glass(20, 202));
        listFrame.setClipToOutline(true);
        listFrame.setElevation(dp(7));
        backupList = new ListView(this);
        backupList.setDivider(new InsetDrawable(
            new ColorDrawable(Color.argb(78, 118, 130, 150)),
            dp(17),
            0,
            dp(17),
            0
        ));
        backupList.setDividerHeight(dp(1));
        backupList.setClipToPadding(false);
        backupList.setPadding(0, dp(5), 0, dp(7));
        backupList.setVerticalScrollBarEnabled(false);
        backupList.setOverScrollMode(View.OVER_SCROLL_NEVER);
        backupList.setSelector(android.R.color.transparent);
        backupList.setBackgroundColor(Color.TRANSPARENT);
        backupList.setCacheColorHint(Color.TRANSPARENT);
        backupAdapter = new BackupAdapter();
        backupList.setAdapter(backupAdapter);
        listFrame.addView(backupList, match());
        backupEmpty = text("还没有备份\n点上面的按钮可以现在备份一次", 14, TEXT_MUTED, Typeface.NORMAL, Gravity.CENTER);
        backupEmpty.setLineSpacing(0, 1.25f);
        backupEmpty.setVisibility(View.GONE);
        listFrame.addView(backupEmpty, match());
        page.addView(listFrame, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ));
        return page;
    }

    private View buildAboutPage() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(true);
        LinearLayout page = pageContainer();
        page.setPadding(0, 0, 0, dp(24));
        scrollView.addView(page, fullWidth());

        page.addView(aboutCard(
            "这个工具能做什么",
            "它能读取并修改这台平板上 Phigros 保存的本地成绩。可以按歌名、作者或难度查找，直接修改总分、准确率和全连状态。每次修改前都会自动备份。"
        ));
        page.addView(aboutCard(
            "第一次使用怎么做",
            "1. 授予 root 权限。\n2. 完全退出 Phigros。\n3. 点右上角刷新。\n4. 点一条成绩并填写数据。\n5. 核对后确认修改。\n6. 打开 Phigros 查看结果。"
        ));
        page.addView(aboutCard(
            "成绩状态怎么看",
            "普通成绩：不勾选全连。\n全连（FC）：勾选全连。\n全 Perfect（AP）：勾选全连，并且分数填 1000000、准确率填 100。\n游戏本机只保存总分、准确率和全连状态，不保存 P/G/B/M 明细，所以本应用不再反推判定数量。"
        ));
        page.addView(aboutCard(
            "单曲 RKS 是什么",
            "成绩单里的 RKS 是这一条成绩在当前谱面、当前准确率下算出的单曲水平值，只用于查看，不会写进游戏存档。成绩单和编辑窗口都会显示每条成绩的谱面定数与单曲 RKS。这里不计算或显示玩家总 RKS。"
        ));
        page.addView(aboutCard(
            "备份说明",
            "每次修改前，应用会自动保留旧成绩。也可以在“备份恢复”页手动备份。卸载应用会删掉应用内的备份，重要成绩请另外保留一份。"
        ));
        page.addView(aboutCard(
            "这个应用会产生哪些文件",
            "自动备份文件：\n/data/user/0/com.phigros.scoreeditor/files/score_backups/playerprefs-自动-日期时间.xml\n\n"
                + "手动备份文件：\n/data/user/0/com.phigros.scoreeditor/files/score_backups/playerprefs-手动-日期时间.xml\n\n"
                + "读取时使用的临时文件：\n/data/user/0/com.phigros.scoreeditor/cache/playerprefs.stage.xml\n\n"
                + "写入时使用的临时文件：\n/data/user/0/com.phigros.scoreeditor/cache/playerprefs.new.xml\n\n"
                + "这些临时文件会被反复替换，不需要手动管理。"
        ));
        page.addView(aboutCard(
            "不会另外复制游戏存档",
            "修改成绩时，本应用只替换 Phigros 原来的成绩文件，不会在游戏目录里长期保留新文件。写入过程中出现的临时文件，正常完成后会被替换掉。"
        ));
        page.addView(aboutCard(
            "安全和免责声明",
            "本工具只处理这台平板上的本地成绩，不联网，也不会修改游戏安装包。修改成绩可能违反游戏规则或影响账号，风险由使用者承担。重要成绩请先在备份页手动备份。"
        ));

        TextView footer = text("PhiScore  v1.2.2", 12, TEXT_MUTED, Typeface.NORMAL, Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, 0);
        page.addView(footer, fullWidth());
        return scrollView;
    }

    private View aboutCard(String titleText, String bodyText) {
        LinearLayout card = card();
        card.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView title = text(titleText, 18, TEXT, Typeface.BOLD, Gravity.START);
        card.addView(title, fullWidth());
        TextView body = text(bodyText, 14, TEXT_MUTED, Typeface.NORMAL, Gravity.START);
        body.setLineSpacing(dp(5), 1f);
        body.setTextIsSelectable(true);
        body.setPadding(0, dp(9), 0, 0);
        card.addView(body, fullWidth());
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(0, 0, 0, dp(11));
        wrapper.addView(card, fullWidth());
        return wrapper;
    }

    private void selectTab(int index) {
        View[] pages = {scorePage, backupPage, aboutPage};
        if (currentTab != index) {
            for (int pageIndex = 0; pageIndex < pages.length; pageIndex++) {
                View page = pages[pageIndex];
                if (pageIndex == index) {
                    page.setVisibility(View.VISIBLE);
                    page.setAlpha(0f);
                    page.setTranslationY(dp(9));
                    page.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(220)
                        .setInterpolator(new PathInterpolator(0.22f, 0.82f, 0.26f, 1f))
                        .start();
                } else {
                    page.animate().cancel();
                    page.setVisibility(View.GONE);
                    page.setAlpha(1f);
                    page.setTranslationY(0f);
                }
            }
            currentTab = index;
        }
        for (int tabIndex = 0; tabIndex < tabs.length; tabIndex++) {
            boolean selected = tabIndex == index;
            ((TextView) tabs[tabIndex]).setTextColor(selected ? TEXT : TEXT_MUTED);
            ((TextView) tabs[tabIndex]).setTypeface(Typeface.create(
                "sans-serif",
                selected ? Typeface.BOLD : Typeface.NORMAL
            ));
        }
        moveTabIndicator(index, currentTab >= 0);
        if (index == 1) {
            refreshBackupList();
        }
    }

    private void refreshAll(boolean showSuccessToast) {
        if (!busy.compareAndSet(false, true)) {
            return;
        }
        setBusy(true);
        rootBadge.setText("正在检查权限");
        rootBadge.setTextColor(WARNING);
        listEmpty.setText("正在读取本地成绩");
        listEmpty.setVisibility(allRecords.isEmpty() ? View.VISIBLE : View.GONE);
        executor.execute(() -> {
            try {
                RootManager.Result rootResult = rootManager.checkRoot();
                if (!rootResult.ok || !rootResult.output.contains("uid=0")) {
                    throw new Exception("需要 root 权限");
                }
                boolean running = rootManager.isGameRunning();
                File staged = rootManager.stageSave();
                Document document = store.load(staged);
                List<ScoreRecord> records = store.records(document);
                try {
                    if (chartCatalog == null) {
                        chartCatalog = ChartCatalog.load(MainActivity.this);
                    }
                    chartCatalog.enrich(records);
                    chartCatalogError = null;
                } catch (Exception error) {
                    chartCatalogError = "谱面定数读取失败，单曲 RKS 暂时无法显示。";
                }
                if (records.isEmpty()) {
                    throw new Exception("没有读到成绩。请确认游戏已经登录过，并且当前版本是 Phigros 4.0.1。");
                }
                mainHandler.post(() -> {
                    rootState = "ready";
                    gameRunning = running;
                    loadedDocument = document;
                    allRecords.clear();
                    allRecords.addAll(records);
                    rebuildDifficultyFilters();
                    applyFilters();
                    updateRootBadge();
                    setBusy(false);
                    busy.set(false);
                    refreshBackupList();
                    if (showSuccessToast) {
                        toast("读取完成，共 " + records.size() + " 条成绩");
                    }
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    rootState = error.getMessage() != null
                        && (error.getMessage().contains("root") || error.getMessage().contains("Root"))
                        ? "denied"
                        : "error";
                    updateRootBadge();
                    listEmpty.setText(friendlyError(error));
                    listEmpty.setVisibility(View.VISIBLE);
                    scoreCount.setText("读取失败");
                    setBusy(false);
                    busy.set(false);
                    if (showSuccessToast) {
                        toast(friendlyError(error));
                    }
                });
            }
        });
    }

    private void applyFilters() {
        String query = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        visibleRecords.clear();
        for (ScoreRecord record : allRecords) {
            boolean difficultyMatches = "全部".equals(activeDifficulty)
                || activeDifficulty.equalsIgnoreCase(record.difficulty);
            boolean queryMatches = query.isEmpty() || record.searchText().contains(query);
            if (difficultyMatches && queryMatches) {
                visibleRecords.add(record);
            }
        }
        if (scoreAdapter != null) {
            scoreAdapter.notifyDataSetChanged();
        }
        if (scoreCount != null) {
            scoreCount.setText("共 " + allRecords.size() + " 条成绩");
        }
        updateSummaryHint();
        if (listEmpty != null) {
            if (allRecords.isEmpty()) {
                listEmpty.setText(rootState.equals("checking") ? "正在读取本地成绩" : "没有可显示的成绩");
            } else if (visibleRecords.isEmpty()) {
                listEmpty.setText("没有找到符合条件的成绩\n换个歌名或难度试试");
            }
            listEmpty.setVisibility(visibleRecords.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void updateSummaryHint() {
        if (summaryHint == null) {
            return;
        }
        int missing = 0;
        for (ScoreRecord record : allRecords) {
            if (!record.chartMatched) {
                missing++;
            }
        }
        StringBuilder hint = new StringBuilder(
            "点按成绩即可修改，写入前会自动备份。\n"
                + "单曲 RKS 由本地准确率实时计算，不会写入存档。"
        );
        if (missing > 0) {
            hint.append("\n有 ")
                .append(missing)
                .append(" 条成绩未匹配谱面定数，RKS 显示“暂无”。");
        }
        if (chartCatalogError != null) {
            hint.append("\n").append(chartCatalogError);
        }
        summaryHint.setText(hint);
    }

    private void rebuildDifficultyFilters() {
        if (filterRow == null) {
            return;
        }
        Set<String> difficulties = new LinkedHashSet<>();
        difficulties.add("全部");
        List<String> order = Arrays.asList("EZ", "HD", "IN", "AT", "Legacy");
        Set<String> found = new LinkedHashSet<>();
        for (ScoreRecord record : allRecords) {
            found.add(record.difficulty);
        }
        for (String candidate : order) {
            if (found.contains(candidate)) {
                difficulties.add(candidate);
            }
        }
        for (String candidate : found) {
            difficulties.add(candidate);
        }
        if (!difficulties.contains(activeDifficulty)) {
            activeDifficulty = "全部";
        }
        filterRow.removeAllViews();
        for (String difficulty : difficulties) {
            TextView chip = text(
                difficultyChipLabel(difficulty),
                13,
                difficulty.equals(activeDifficulty) ? Color.WHITE : TEXT_MUTED,
                difficulty.equals(activeDifficulty) ? Typeface.BOLD : Typeface.NORMAL,
                Gravity.CENTER
            );
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(16), 0, dp(16), 0);
            chip.setBackground(difficulty.equals(activeDifficulty)
                ? accentGradient(12)
                : selectable(glass(12, 170), liquidPressed(12)));
            if (difficulty.equals(activeDifficulty)) {
                chip.setElevation(dp(3));
            }
            attachPressAnimation(chip);
            chip.setOnClickListener(view -> {
                activeDifficulty = difficulty;
                rebuildDifficultyFilters();
                applyFilters();
            });
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(34)
            );
            chipParams.rightMargin = dp(8);
            filterRow.addView(chip, chipParams);
        }
    }

    private void showEditDialog(ScoreRecord record) {
        if (loadedDocument == null) {
            toast("请先点右上角刷新成绩");
            return;
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(24), dp(24), dp(22));

        TextView difficulty = chip(difficultyChipLabel(record.difficulty));
        panel.addView(difficulty, wrap());
        TextView song = text(record.song, 23, TEXT, Typeface.BOLD, Gravity.START);
        song.setMaxLines(2);
        song.setEllipsize(TextUtils.TruncateAt.END);
        song.setPadding(0, dp(12), 0, 0);
        panel.addView(song, fullWidth());
        TextView artist = text(record.artist, 13, TEXT_MUTED, Typeface.NORMAL, Gravity.START);
        artist.setPadding(0, dp(5), 0, dp(8));
        panel.addView(artist, fullWidth());

        TextView chartMeta = text(
            chartSummary(record),
            13,
            record.chartMatched && record.rksEligible ? ACCENT : WARNING,
            Typeface.BOLD,
            Gravity.START
        );
        chartMeta.setPadding(0, 0, 0, dp(18));
        panel.addView(chartMeta, fullWidth());

        TextView beforeTitle = text("修改前的成绩", 12, TEXT_MUTED, Typeface.BOLD, Gravity.START);
        panel.addView(beforeTitle, fullWidth());
        TextView before = text(
            record.scoreText() + " 分  ·  " + record.accuracyText() + "  ·  " + record.statusLabel(),
            14,
            TEXT,
            Typeface.NORMAL,
            Gravity.START
        );
        before.setPadding(0, dp(6), 0, dp(19));
        panel.addView(before, fullWidth());

        View sectionDivider = new View(this);
        sectionDivider.setBackgroundColor(STROKE);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(1)
        );
        dividerParams.bottomMargin = dp(20);
        panel.addView(sectionDivider, dividerParams);

        EditText scoreInput = inputBox("填 0 到 1000000 的整数", InputType.TYPE_CLASS_NUMBER);
        scoreInput.setText(String.valueOf(record.score));
        scoreInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        panel.addView(fieldLabel("新分数（0 到 1000000）"), fullWidth());
        panel.addView(scoreInput, fixedHeight(dp(50), bottomMargin(dp(12))));

        EditText accuracyInput = inputBox("例如 99.1234", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        accuracyInput.setText(plainAccuracy(record.accuracy));
        accuracyInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(9)});
        panel.addView(fieldLabel("新准确率（0 到 100，不用输入百分号）"), fullWidth());
        panel.addView(accuracyInput, fixedHeight(dp(50), bottomMargin(dp(12))));

        CheckBox fullCombo = new CheckBox(this);
        fullCombo.setText("标记为全连（FC）");
        fullCombo.setTextSize(15);
        fullCombo.setTextColor(TEXT);
        fullCombo.setButtonTintList(ColorStateList.valueOf(ACCENT));
        fullCombo.setChecked(record.fc == 1);
        fullCombo.setPadding(0, dp(2), 0, dp(9));
        panel.addView(fullCombo, fullWidth());

        CheckBox allPerfect = new CheckBox(this);
        allPerfect.setText("AP（全 Perfect）");
        allPerfect.setTextSize(15);
        allPerfect.setTextColor(TEXT);
        allPerfect.setButtonTintList(ColorStateList.valueOf(ACCENT));
        allPerfect.setChecked(record.score == 1000000 && record.accuracy >= 100.0 && record.fc == 1);
        allPerfect.setPadding(0, dp(2), 0, dp(9));
        panel.addView(allPerfect, fullWidth());

        TextView apHint = text(
            "勾选 AP 后，会自动写入 1000000 分、100% 准确率和全连状态；取消勾选后可以手动修改三项。",
            12,
            TEXT_MUTED,
            Typeface.NORMAL,
            Gravity.START
        );
        panel.addView(apHint, fullWidth());

        Runnable syncAllPerfectControls = () -> {
            boolean manual = !allPerfect.isChecked();
            scoreInput.setEnabled(manual);
            accuracyInput.setEnabled(manual);
            fullCombo.setEnabled(manual);
            scoreInput.setAlpha(manual ? 1f : 0.58f);
            accuracyInput.setAlpha(manual ? 1f : 0.58f);
            fullCombo.setAlpha(manual ? 1f : 0.58f);
        };
        allPerfect.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                scoreInput.setText("1000000");
                accuracyInput.setText("100");
                fullCombo.setChecked(true);
            }
            syncAllPerfectControls.run();
        });
        syncAllPerfectControls.run();

        TextView saveHint = text(
            "游戏本机只保存总分、准确率和全连状态，不保存 P/G/B/M 明细。这里直接修改这三项。",
            11,
            TEXT_MUTED,
            Typeface.NORMAL,
            Gravity.START
        );
        saveHint.setPadding(0, dp(10), 0, dp(8));
        panel.addView(saveHint, fullWidth());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(panel, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(frostedSurface(24));
        shell.setClipToOutline(true);
        shell.setElevation(dp(20));
        shell.addView(scroll, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ));

        View actionDivider = new View(this);
        actionDivider.setBackgroundColor(Color.argb(64, 105, 118, 140));
        shell.addView(actionDivider, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(1)
        ));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setPadding(dp(18), dp(12), dp(18), dp(14));
        TextView cancel = text("取消", 15, TEXT, Typeface.BOLD, Gravity.CENTER);
        cancel.setPadding(dp(18), 0, dp(18), 0);
        cancel.setBackground(selectable(glass(13, 165), liquidPressed(13)));
        actions.addView(cancel, size(dp(78), dp(46)));
        TextView next = text("下一步核对", 15, Color.WHITE, Typeface.BOLD, Gravity.CENTER);
        next.setPadding(dp(18), 0, dp(18), 0);
        next.setBackground(selectable(accentGradient(13), round(Color.rgb(7, 107, 215), 13)));
        next.setElevation(dp(3));
        LinearLayout.LayoutParams nextParams = size(dp(150), dp(46));
        nextParams.leftMargin = dp(9);
        actions.addView(next, nextParams);
        attachPressAnimation(cancel);
        attachPressAnimation(next);
        shell.addView(actions, fullWidth());

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(shell)
            .create();
        cancel.setOnClickListener(view -> dialog.dismiss());
        next.setOnClickListener(view -> {
            int score;
            String accuracy;
            if (allPerfect.isChecked()) {
                score = 1000000;
                accuracy = "100";
            } else {
                Integer parsedScore = parseScore(scoreInput.getText().toString());
                String parsedAccuracy = normalizeAccuracy(accuracyInput.getText().toString());
                if (parsedScore == null) {
                    scoreInput.setError("请填 0 到 1000000 的整数");
                    return;
                }
                if (parsedAccuracy == null) {
                    accuracyInput.setError("请填 0 到 100 的准确率");
                    return;
                }
                score = parsedScore;
                accuracy = parsedAccuracy;
            }
            dialog.dismiss();
            checkGameAndConfirm(record, score, accuracy, allPerfect.isChecked() || fullCombo.isChecked());
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.34f);
            window.setLayout(
                Math.min(getResources().getDisplayMetrics().widthPixels - dp(36), dp(560)),
                Math.min(getResources().getDisplayMetrics().heightPixels - dp(48), dp(760))
            );
        }
        shell.setAlpha(0f);
        shell.setScaleX(0.94f);
        shell.setScaleY(0.94f);
        shell.setTranslationY(dp(14));
        shell.post(() -> shell.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(250)
            .setInterpolator(new PathInterpolator(0.2f, 0.82f, 0.24f, 1f))
            .start());
    }

    private void checkGameAndConfirm(ScoreRecord record, int score, String accuracy, boolean fc) {
        checkGameRunning(running -> {
            if (running) {
                showGlassMessage(
                    "请先完全退出 Phigros",
                    "游戏还在运行。请打开最近任务，把 Phigros 完全划掉，然后点右上角刷新，再试一次。",
                    null,
                    null,
                    "知道了",
                    null
                );
                return;
            }
            String newStatus = fc
                ? (score == 1000000 && Double.parseDouble(accuracy) >= 100.0 ? "全 Perfect（AP）" : "全连（FC）")
                : "普通成绩";
            String message = record.song + "  " + record.difficulty
                + "\n\n总分：" + String.format(Locale.US, "%,d", record.score)
                + "  →  " + String.format(Locale.US, "%,d", score)
                + "\n准确率：" + record.accuracyText()
                + "  →  " + trimDecimal(accuracy) + "%"
                + "\n成绩状态：" + record.statusLabel() + "  →  " + newStatus
                + "\n\n确认后才会写入。写入前会自动备份，游戏必须处于关闭状态。";
            showGlassMessage(
                "核对一下，准备修改",
                message,
                "取消",
                null,
                "确认修改成绩",
                () -> saveRecord(record, score, accuracy, fc)
            );
        });
    }

    private void saveRecord(ScoreRecord record, int score, String accuracy, boolean fc) {
        if (!busy.compareAndSet(false, true)) {
            toast("当前有操作正在进行");
            return;
        }
        setBusy(true);
        executor.execute(() -> {
            try {
                store.updateRecord(loadedDocument, record, score, accuracy, fc);
                File newSave = new File(getCacheDir(), "playerprefs.new.xml");
                store.writeEncrypted(loadedDocument, newSave);
                File backup = rootManager.createAutomaticBackup(false);
                rootManager.installSave(newSave, backup);

                File staged = rootManager.stageSave();
                Document verifiedDocument = store.load(staged);
                ScoreRecord verified = null;
                for (ScoreRecord candidate : store.records(verifiedDocument)) {
                    if (candidate.key.equals(record.key)) {
                        verified = candidate;
                        break;
                    }
                }
                if (verified == null || verified.score != score
                    || Math.abs(verified.accuracy - Double.parseDouble(accuracy)) > 0.000001
                    || verified.fc != (fc ? 1 : 0)) {
                    throw new Exception("写入后检查没有通过。修改前的备份还在，可以恢复。");
                }
                ScoreRecord finalVerified = verified;
                mainHandler.post(() -> {
                    toast("修改成功，已经重新读取确认");
                    setBusy(false);
                    busy.set(false);
                    refreshAll(false);
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    setBusy(false);
                    busy.set(false);
                    showGlassMessage(
                        "这次没有改成功",
                        friendlyError(error) + "\n\n已经创建的备份不会被删除，可以放心。",
                        null,
                        null,
                        "知道了",
                        null
                    );
                });
            }
        });
    }

    private void createManualBackup() {
        if (!busy.compareAndSet(false, true)) {
            toast("当前有操作正在进行");
            return;
        }
        setBusy(true);
        executor.execute(() -> {
            try {
                RootManager.Result rootResult = rootManager.checkRoot();
                if (!rootResult.ok) {
                    throw new Exception("需要 root 权限");
                }
                rootManager.createAutomaticBackup(true);
                mainHandler.post(() -> {
                    setBusy(false);
                    busy.set(false);
                    refreshBackupList();
                    toast("当前成绩已经备份好");
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    setBusy(false);
                    busy.set(false);
                    toast(friendlyError(error));
                });
            }
        });
    }

    private void confirmRestore(RootManager.BackupEntry entry) {
        checkGameRunning(running -> {
            if (running) {
                showGlassMessage(
                    "请先完全退出 Phigros",
                    "恢复备份时游戏必须关闭。否则游戏可能把刚恢复的成绩又覆盖掉。",
                    null,
                    null,
                    "知道了",
                    null
                );
                return;
            }
            showGlassMessage(
                "要用这份备份恢复吗",
                formatBackupTime(entry.time)
                    + "\n\n恢复后，这份备份会替换当前成绩。应用会先把当前成绩另存一份，防止误操作。",
                "取消",
                null,
                "用这份备份恢复",
                () -> restoreBackup(entry)
            );
        });
    }

    private void showGlassMessage(
        String titleText,
        String messageText,
        String cancelText,
        Runnable cancelAction,
        String primaryText,
        Runnable primaryAction
    ) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(23), dp(24), dp(18));

        TextView title = text(titleText, 21, TEXT, Typeface.BOLD, Gravity.START);
        panel.addView(title, fullWidth());

        TextView message = text(messageText, 14.5f, TEXT_MUTED, Typeface.NORMAL, Gravity.START);
        message.setLineSpacing(dp(4), 1f);
        message.setTextIsSelectable(true);
        message.setPadding(0, dp(12), 0, dp(17));
        panel.addView(message, fullWidth());

        final AlertDialog[] ownerRef = new AlertDialog[1];
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        if (cancelText != null) {
            TextView cancel = text(cancelText, 14.5f, TEXT, Typeface.BOLD, Gravity.CENTER);
            cancel.setPadding(dp(16), 0, dp(16), 0);
            cancel.setBackground(selectable(glass(13, 165), liquidPressed(13)));
            actions.addView(cancel, size(dp(82), dp(46)));
            attachPressAnimation(cancel);
            cancel.setOnClickListener(view -> {
                AlertDialog owner = ownerRef[0];
                if (owner != null) {
                    owner.dismiss();
                }
                if (cancelAction != null) {
                    cancelAction.run();
                }
            });
        }

        TextView primary = text(primaryText, 14.5f, Color.WHITE, Typeface.BOLD, Gravity.CENTER);
        primary.setPadding(dp(16), 0, dp(16), 0);
        primary.setBackground(selectable(accentGradient(13), round(Color.rgb(7, 107, 215), 13)));
        primary.setElevation(dp(3));
        LinearLayout.LayoutParams primaryParams = size(dp(160), dp(46));
        if (cancelText != null) {
            primaryParams.leftMargin = dp(9);
        }
        actions.addView(primary, primaryParams);
        attachPressAnimation(primary);
        panel.addView(actions, fullWidth());

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(1), dp(1), dp(1), dp(1));
        shell.setBackground(frostedSurface(24));
        shell.setClipToOutline(true);
        shell.setElevation(dp(20));
        shell.addView(panel, fullWidth());

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(shell)
            .create();
        ownerRef[0] = dialog;
        primary.setOnClickListener(view -> {
            dialog.dismiss();
            if (primaryAction != null) {
                primaryAction.run();
            }
        });
        dialog.show();

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.34f);
            window.setLayout(
                Math.min(getResources().getDisplayMetrics().widthPixels - dp(40), dp(560)),
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
        shell.setAlpha(0f);
        shell.setScaleX(0.95f);
        shell.setScaleY(0.95f);
        shell.setTranslationY(dp(12));
        shell.post(() -> shell.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(230)
            .setInterpolator(new PathInterpolator(0.2f, 0.82f, 0.24f, 1f))
            .start());
    }

    private void restoreBackup(RootManager.BackupEntry entry) {
        if (!busy.compareAndSet(false, true)) {
            toast("当前有操作正在进行");
            return;
        }
        setBusy(true);
        executor.execute(() -> {
            try {
                rootManager.restoreBackup(entry.file);
                mainHandler.post(() -> {
                    setBusy(false);
                    busy.set(false);
                    toast("恢复完成，已经重新读取成绩");
                    selectTab(0);
                    refreshAll(false);
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    setBusy(false);
                    busy.set(false);
                    toast(friendlyError(error));
                });
            }
        });
    }

    private void checkGameRunning(Callback<Boolean> callback) {
        executor.execute(() -> {
            boolean running = rootManager.isGameRunning();
            mainHandler.post(() -> callback.run(running));
        });
    }

    private void refreshBackupList() {
        if (backupAdapter == null) {
            return;
        }
        List<RootManager.BackupEntry> entries = rootManager.listBackups();
        backupAdapter.setEntries(entries);
        backupEmpty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setBusy(boolean isBusy) {
        progress.setVisibility(isBusy ? View.VISIBLE : View.GONE);
        refreshButton.setVisibility(isBusy ? View.INVISIBLE : View.VISIBLE);
    }

    private void updateRootBadge() {
        if ("ready".equals(rootState)) {
            rootBadge.setText("ROOT 可用");
            rootBadge.setTextColor(SUCCESS);
            rootBadge.setBackground(softGlassPill(SUCCESS_SOFT));
        } else if ("denied".equals(rootState)) {
            rootBadge.setText("需要 ROOT");
            rootBadge.setTextColor(DANGER);
            rootBadge.setBackground(softGlassPill(DANGER_SOFT));
        } else if ("error".equals(rootState)) {
            rootBadge.setText("读取有问题");
            rootBadge.setTextColor(DANGER);
            rootBadge.setBackground(softGlassPill(DANGER_SOFT));
        } else {
            rootBadge.setText("正在检查权限");
            rootBadge.setTextColor(WARNING);
            rootBadge.setBackground(softGlassPill(WARNING_SOFT));
        }
    }

    private static Integer parseScore(String value) {
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed >= 0 && parsed <= 1000000 ? parsed : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String normalizeAccuracy(String value) {
        try {
            BigDecimal decimal = new BigDecimal(value.trim());
            if (decimal.compareTo(BigDecimal.ZERO) < 0 || decimal.compareTo(new BigDecimal("100")) > 0) {
                return null;
            }
            if (decimal.scale() > 6) {
                decimal = decimal.setScale(6, BigDecimal.ROUND_HALF_UP);
            }
            return decimal.stripTrailingZeros().toPlainString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String plainAccuracy(double accuracy) {
        BigDecimal decimal = BigDecimal.valueOf(accuracy).stripTrailingZeros();
        return decimal.toPlainString();
    }

    private static String trimDecimal(String value) {
        return new BigDecimal(value).stripTrailingZeros().toPlainString();
    }

    private String friendlyError(Exception error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty()
            ? "需要 root 权限"
            : message;
    }

    private final class ScoreAdapter extends BaseAdapter {
        @Override public int getCount() { return visibleRecords.size(); }
        @Override public Object getItem(int position) { return visibleRecords.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Holder holder;
            if (convertView == null) {
                LinearLayout card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setMinimumHeight(dp(104));
                card.setPadding(dp(18), dp(15), dp(18), dp(14));
                card.setBackground(selectable(
                    round(Color.TRANSPARENT, 0),
                    round(PRESSED, 0)
                ));
                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setGravity(Gravity.CENTER_VERTICAL);
                TextView difficulty = text("", 10, TEXT_MUTED, Typeface.BOLD, Gravity.CENTER);
                difficulty.setGravity(Gravity.CENTER);
                difficulty.setPadding(dp(9), dp(5), dp(9), dp(5));
                difficulty.setBackground(round(Color.argb(150, 233, 239, 248), 8));
                top.addView(difficulty, wrap());
                TextView song = text("", 16, TEXT, Typeface.BOLD, Gravity.START);
                song.setSingleLine(true);
                song.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams songParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                songParams.leftMargin = dp(10);
                top.addView(song, songParams);
                TextView score = text("", 18, TEXT, Typeface.BOLD, Gravity.END);
                score.setSingleLine(true);
                score.setPadding(dp(12), 0, 0, 0);
                top.addView(score, wrap());
                card.addView(top, fullWidth());
                TextView artist = text("", 12, TEXT_MUTED, Typeface.NORMAL, Gravity.START);
                artist.setSingleLine(true);
                artist.setEllipsize(TextUtils.TruncateAt.END);
                artist.setPadding(0, dp(6), 0, dp(9));
                card.addView(artist, fullWidth());
                LinearLayout bottom = new LinearLayout(MainActivity.this);
                bottom.setGravity(Gravity.CENTER_VERTICAL);
                TextView accuracy = text("", 13, TEXT_MUTED, Typeface.NORMAL, Gravity.START);
                accuracy.setSingleLine(true);
                accuracy.setEllipsize(TextUtils.TruncateAt.END);
                bottom.addView(accuracy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView rks = text("", 11, ACCENT, Typeface.BOLD, Gravity.CENTER);
                rks.setGravity(Gravity.CENTER);
                rks.setSingleLine(true);
                rks.setPadding(dp(9), dp(4), dp(9), dp(4));
                LinearLayout.LayoutParams rksParams = wrap();
                rksParams.leftMargin = dp(8);
                bottom.addView(rks, rksParams);
                TextView status = text("", 10, SUCCESS, Typeface.BOLD, Gravity.CENTER);
                status.setGravity(Gravity.CENTER);
                status.setSingleLine(true);
                status.setPadding(dp(9), dp(4), dp(9), dp(4));
                LinearLayout.LayoutParams statusParams = wrap();
                statusParams.leftMargin = dp(6);
                bottom.addView(status, statusParams);
                card.addView(bottom, fullWidth());
                holder = new Holder(difficulty, song, artist, score, accuracy, rks, status);
                card.setTag(holder);
                convertView = card;
            } else {
                holder = (Holder) convertView.getTag();
            }
            ScoreRecord record = visibleRecords.get(position);
            String difficultyText = difficultyChipLabel(record.difficulty);
            if (record.chartMatched && record.rksEligible) {
                difficultyText += "  ·  " + record.chartConstantText();
            }
            holder.difficulty.setText(difficultyText);
            holder.song.setText(record.song);
            holder.artist.setText(record.artist);
            holder.score.setText(record.scoreText());
            holder.accuracy.setText("准确率 " + record.accuracyText());
            holder.rks.setText(record.songRksText());
            holder.rks.setTextColor(record.rksEligible ? ACCENT : WARNING);
            holder.rks.setBackground(
                record.rksEligible
                    ? round(ACCENT_DARK, 9)
                    : round(WARNING_SOFT, 9)
            );
            holder.status.setText(statusShortLabel(record));
            boolean allPerfect = record.isAllPerfect();
            boolean fullCombo = record.fc == 1;
            holder.status.setTextColor(allPerfect ? ACCENT : (fullCombo ? SUCCESS : TEXT_MUTED));
            holder.status.setBackground(
                allPerfect
                    ? round(ACCENT_DARK, 9)
                    : (fullCombo ? round(SUCCESS_SOFT, 9) : round(Color.argb(145, 239, 242, 248), 9))
            );
            return convertView;
        }
    }

    private final class BackupAdapter extends BaseAdapter {
        private final List<RootManager.BackupEntry> entries = new ArrayList<>();

        void setEntries(List<RootManager.BackupEntry> newEntries) {
            entries.clear();
            entries.addAll(newEntries);
            notifyDataSetChanged();
        }

        @Override public int getCount() { return entries.size(); }
        @Override public Object getItem(int position) { return entries.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout card;
            if (convertView == null) {
                card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(dp(16), dp(14), dp(12), dp(14));
                card.setBackground(selectable(
                    round(Color.TRANSPARENT, 0),
                    round(PRESSED, 0)
                ));
            } else {
                card = (LinearLayout) convertView;
                card.removeAllViews();
            }
            RootManager.BackupEntry entry = entries.get(position);
            LinearLayout details = new LinearLayout(MainActivity.this);
            details.setOrientation(LinearLayout.VERTICAL);
            TextView date = text(formatBackupTime(entry.time), 15, TEXT, Typeface.BOLD, Gravity.START);
            date.setSingleLine(true);
            details.addView(date, fullWidth());
            String type = entry.file.getName().contains("-手动-") ? "手动备份" : "自动备份";
            TextView meta = text(type + "  ·  " + formatFileSize(entry.size), 12, TEXT_MUTED, Typeface.NORMAL, Gravity.START);
            meta.setPadding(0, dp(5), 0, 0);
            details.addView(meta, fullWidth());
            card.addView(details, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button restore = actionButton("恢复", ACCENT_DARK, ACCENT);
            restore.setOnClickListener(view -> confirmRestore(entry));
            card.addView(restore, size(dp(80), dp(44)));
            return card;
        }
    }

    private static final class Holder {
        final TextView difficulty;
        final TextView song;
        final TextView artist;
        final TextView score;
        final TextView accuracy;
        final TextView rks;
        final TextView status;

        Holder(
            TextView difficulty,
            TextView song,
            TextView artist,
            TextView score,
            TextView accuracy,
            TextView rks,
            TextView status
        ) {
            this.difficulty = difficulty;
            this.song = song;
            this.artist = artist;
            this.score = score;
            this.accuracy = accuracy;
            this.rks = rks;
            this.status = status;
        }
    }

    private interface Callback<T> {
        void run(T value);
    }

    private LinearLayout pageContainer() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        return page;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(20, 206));
        card.setElevation(dp(7));
        return card;
    }

    private TextView fieldLabel(String textValue) {
        TextView text = text(textValue, 12, TEXT_MUTED, Typeface.BOLD, Gravity.START);
        text.setPadding(0, 0, 0, dp(6));
        return text;
    }

    private EditText inputBox(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(16);
        input.setTextColor(TEXT);
        input.setHintTextColor(TEXT_MUTED);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setIncludeFontPadding(false);
        input.setPadding(dp(15), 0, dp(15), 0);
        input.setBackground(roundWithStroke(Color.argb(176, 242, 246, 252), 13, Color.argb(110, 255, 255, 255)));
        return input;
    }

    private TextView chip(String value) {
        TextView chip = text(value, 12, ACCENT, Typeface.BOLD, Gravity.CENTER);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(11), dp(5), dp(11), dp(5));
        chip.setBackground(softGlassPill(ACCENT_DARK));
        return chip;
    }

    private static String difficultyChipLabel(String difficulty) {
        switch (difficulty) {
            case "全部":
                return "ALL";
            case "EZ":
                return "EZ";
            case "HD":
                return "HD";
            case "IN":
                return "IN";
            case "AT":
                return "AT";
            case "Legacy":
                return "Legacy";
            default:
                return difficulty;
        }
    }

    private static String statusShortLabel(ScoreRecord record) {
        if (record.isAllPerfect()) {
            return "AP";
        }
        return record.fc == 1 ? "FC" : "普通";
    }

    private static String chartSummary(ScoreRecord record) {
        if (!record.chartMatched) {
            return "谱面定数暂无  ·  单曲 RKS 暂无";
        }
        if (!record.rksEligible) {
            return "Legacy  ·  不计入单曲 RKS";
        }
        return "定数 " + record.chartConstantText() + "  ·  单曲 " + record.songRksText();
    }

    private TextView text(String value, float size, int color, int style, int gravity) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setTypeface(Typeface.create("sans", style));
        text.setGravity(gravity);
        text.setIncludeFontPadding(false);
        return text;
    }

    private Button actionButton(String label, int background, int foreground) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14.5f);
        button.setTextColor(foreground);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setAllCaps(false);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setMinHeight(0);
        button.setMinWidth(0);
        GradientDrawable normal;
        if (background == ACCENT) {
            normal = accentGradient(13);
        } else {
            normal = gradientRound(lighten(background, 1.06f), background, 13);
            normal.setStroke(dp(1), Color.argb(110, 255, 255, 255));
        }
        button.setBackground(selectable(normal, round(darken(background, 0.91f), 13)));
        button.setStateListAnimator(null);
        button.setElevation(dp(2));
        attachPressAnimation(button);
        return button;
    }

    private void moveTabIndicator(int index, boolean animated) {
        if (tabs == null || tabIndicator == null || index < 0 || index >= tabs.length) {
            return;
        }
        Runnable update = () -> {
            int tabWidth = tabs[index].getWidth();
            if (tabWidth <= 0) {
                tabs[index].postDelayed(() -> moveTabIndicator(index, animated), 32);
                return;
            }
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                tabWidth,
                ViewGroup.LayoutParams.MATCH_PARENT
            );
            params.topMargin = dp(4);
            params.bottomMargin = dp(4);
            tabIndicator.setLayoutParams(params);
            float target = tabs[index].getLeft();
            if (animated) {
                tabIndicator.animate()
                    .translationX(target)
                    .setDuration(260)
                    .setInterpolator(new PathInterpolator(0.22f, 0.84f, 0.24f, 1f))
                    .start();
            } else {
                tabIndicator.animate().cancel();
                tabIndicator.setTranslationX(target);
            }
        };
        if (tabs[index].isLaidOut() && tabs[index].getWidth() > 0) {
            update.run();
        } else {
            tabs[index].post(update);
        }
    }

    private void attachPressAnimation(View view) {
        view.setOnTouchListener((target, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                target.animate().cancel();
                target.animate()
                    .scaleX(0.965f)
                    .scaleY(0.965f)
                    .setDuration(80)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP
                || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                target.animate().cancel();
                target.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(170)
                    .setInterpolator(new OvershootInterpolator(0.38f))
                    .start();
            }
            return false;
        });
    }

    private GradientDrawable glass(int radius, int alpha) {
        int top = Color.argb(clampAlpha(alpha), 255, 255, 255);
        int bottom = Color.argb(clampAlpha(alpha - 26), 239, 246, 255);
        GradientDrawable drawable = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{top, bottom}
        );
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), Color.argb(168, 255, 255, 255));
        return drawable;
    }

    private GradientDrawable glassActive(int radius) {
        GradientDrawable drawable = glass(radius, 226);
        drawable.setStroke(
            dp(1),
            Color.argb(175, Color.red(ACCENT), Color.green(ACCENT), Color.blue(ACCENT))
        );
        return drawable;
    }

    private GradientDrawable frostedSurface(int radius) {
        GradientDrawable drawable = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.argb(250, 255, 255, 255), Color.argb(244, 244, 249, 255)}
        );
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), Color.argb(220, 255, 255, 255));
        return drawable;
    }

    private GradientDrawable softGlassPill(int color) {
        GradientDrawable drawable = round(color, 10);
        drawable.setStroke(dp(1), Color.argb(110, 255, 255, 255));
        return drawable;
    }

    private GradientDrawable accentGradient(int radius) {
        GradientDrawable drawable = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{ACCENT, ACCENT_SECONDARY}
        );
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), Color.argb(80, 255, 255, 255));
        return drawable;
    }

    private GradientDrawable gradientRound(int start, int end, int radius) {
        GradientDrawable drawable = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{start, end}
        );
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private GradientDrawable liquidPressed(int radius) {
        GradientDrawable drawable = round(Color.argb(156, 220, 231, 247), radius);
        drawable.setStroke(dp(1), Color.argb(88, 118, 147, 191));
        return drawable;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private GradientDrawable roundWithStroke(int color, int radius, int strokeColor) {
        GradientDrawable drawable = round(color, radius);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private StateListDrawable selectable(GradientDrawable normal, GradientDrawable pressed) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{}, normal);
        return states;
    }

    private static int lighten(int color, float factor) {
        int red = Math.min(255, Math.round(Color.red(color) * factor));
        int green = Math.min(255, Math.round(Color.green(color) * factor));
        int blue = Math.min(255, Math.round(Color.blue(color) * factor));
        return Color.argb(Color.alpha(color), red, green, blue);
    }

    private static int darken(int color, float factor) {
        int red = Math.max(0, Math.round(Color.red(color) * factor));
        int green = Math.max(0, Math.round(Color.green(color) * factor));
        int blue = Math.max(0, Math.round(Color.blue(color) * factor));
        return Color.argb(Color.alpha(color), red, green, blue);
    }

    private static int clampAlpha(int alpha) {
        return Math.max(0, Math.min(255, alpha));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private static LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        );
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private static LinearLayout.LayoutParams size(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private LinearLayout.LayoutParams bottomMargin(LinearLayout.LayoutParams base) {
        base.bottomMargin = dp(12);
        return base;
    }

    private LinearLayout.LayoutParams bottomMargin(int pixels) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = pixels;
        return params;
    }

    private LinearLayout.LayoutParams fixedHeight(int height, LinearLayout.LayoutParams base) {
        base.height = height;
        return base;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private static String formatBackupTime(long time) {
        return new SimpleDateFormat("yyyy-MM-dd  HH:mm:ss", Locale.CHINA).format(new Date(time));
    }

    private static String formatFileSize(long bytes) {
        if (bytes >= 1024 * 1024) {
            return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
        }
        return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
    }
}
