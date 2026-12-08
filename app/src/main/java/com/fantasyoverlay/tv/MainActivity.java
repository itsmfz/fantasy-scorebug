package com.fantasyoverlay.tv;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.fantasyoverlay.tv.league.LeagueProvider;
import com.fantasyoverlay.tv.league.LeagueProviders;
import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.LeagueSummary;
import com.fantasyoverlay.tv.net.Http;
import com.fantasyoverlay.tv.overlay.OverlayService;
import com.fantasyoverlay.tv.settings.AppSettings;
import com.fantasyoverlay.tv.settings.AppSettings.Shortcut;
import com.fantasyoverlay.tv.setup.FormBuilder;
import com.fantasyoverlay.tv.setup.LaunchConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The setup screen: pick your league, tune the look, then start the scorebug. */
public class MainActivity extends Activity {
    private static final long LEARN_WINDOW_MS = 30_000;
    private static final int[] WIDTHS = {75, 100, 125};
    private static final int[] DURATIONS = {3, 5, 8, 12};
    private static final float[] THRESHOLDS = {0.1f, 0.5f, 1.0f, 2.0f};
    private static final int[] YARDS = {15, 20, 30, 40};

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Http http = new Http();
    private AppSettings settings;
    private FormBuilder form;
    private TextView status;
    private EditText usernameInput;
    private EditText seasonInput;
    private Spinner leaguePicker;
    private List<LeagueSummary> leagues = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settings = new AppSettings(this);
        // Launch extras are applied once, not again when the activity is recreated
        // (for example after a rotation or configuration change).
        handleLaunch(savedInstanceState == null ? getIntent() : null);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleLaunch(intent);
    }

    /** Applies adb launch extras (if any), then (re)builds the screen from saved settings. */
    private void handleLaunch(Intent launch) {
        boolean configured = LaunchConfig.apply(launch, settings);
        buildScreen();
        if (configured) {
            status.setText(R.string.status_configured_by_intent);
        }
        if (LaunchConfig.shouldStart(launch)) {
            startScoreboard();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (status != null && status.getText().length() == 0) {
            status.setText(Settings.canDrawOverlays(this) ? R.string.permission_ok : R.string.permission_missing);
        }
    }

    @Override
    protected void onDestroy() {
        background.shutdownNow();
        super.onDestroy();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (50 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad / 2, pad, pad / 2);
        root.setBackgroundColor(getColor(R.color.setup_background));
        scroll.addView(root);
        setContentView(scroll);

        form = new FormBuilder(this, root);
        form.heading(getString(R.string.setup_title, versionName()), 27, R.color.setup_accent);
        form.heading(getString(R.string.setup_tagline), 17, R.color.setup_text);
        status = form.note("");
        buildLeagueSection();
        buildScoreboardSection();
        buildLookSection();
        buildAlertsSection();
        buildRemoteSection();
        form.note(getString(R.string.footer_note));
    }

    // ---- 1. League -------------------------------------------------------------------------

    private void buildLeagueSection() {
        form.section(R.string.section_league);
        usernameInput = form.input(R.string.label_username, R.string.hint_username,
                settings.sleeperUsername(), false);
        seasonInput = form.input(R.string.label_season, R.string.hint_season,
                settings.seasonOverride(), true);
        form.note(getString(R.string.demo_hint));
        form.button(R.string.button_find_leagues, v -> findLeagues());
        leagues = savedLeagueAsList();
        leaguePicker = form.choice(R.string.label_league, leagues, 0, index -> {
            LeagueSummary league = leagues.get(index);
            if (!league.id.isEmpty() && !league.id.equals(settings.leagueId())) {
                settings.setLeague(league.id, league.name);
                status.setText(getString(R.string.status_league_selected, league.name));
            }
        });
    }

    private List<LeagueSummary> savedLeagueAsList() {
        String id = settings.leagueId();
        if (id.isEmpty()) {
            return Collections.singletonList(new LeagueSummary("", getString(R.string.league_none), ""));
        }
        String name = settings.leagueName().isEmpty() ? "League " + id : settings.leagueName();
        return Collections.singletonList(new LeagueSummary(id, name, ""));
    }

    private void findLeagues() {
        saveTypedFields();
        String username = settings.sleeperUsername();
        if (username.isEmpty()) {
            status.setText(R.string.status_need_username);
            return;
        }
        status.setText(getString(R.string.status_finding_leagues, username));
        String pinnedSeason = settings.seasonOverride();
        LeagueProvider provider = LeagueProviders.forUser(username, http);
        background.execute(() -> {
            try {
                String season = pinnedSeason.isEmpty() ? provider.currentSeason().season : pinnedSeason;
                List<LeagueSummary> found = provider.findLeagues(username, season);
                runOnUiThread(() -> showLeagues(found, username, season));
            } catch (Exception e) {
                String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                runOnUiThread(() -> {
                    if (!isDestroyed()) {
                        status.setText(getString(R.string.status_lookup_failed, reason));
                    }
                });
            }
        });
    }

    private void showLeagues(List<LeagueSummary> found, String username, String season) {
        if (isDestroyed()) {
            return;
        }
        if (found.isEmpty()) {
            status.setText(getString(R.string.status_no_leagues, season, username));
            return;
        }
        leagues = new ArrayList<>(found);
        int selected = 0;
        for (int i = 0; i < leagues.size(); i++) {
            if (leagues.get(i).id.equals(settings.leagueId())) {
                selected = i;
            }
        }
        form.setOptions(leaguePicker, leagues, selected);
        if (found.size() == 1 || settings.leagueId().isEmpty()) {
            LeagueSummary league = leagues.get(selected);
            settings.setLeague(league.id, league.name);
        }
        status.setText(getResources().getQuantityString(R.plurals.status_leagues_found,
                found.size(), found.size()));
    }

    /** Text fields are saved when the user acts, not on every keystroke. */
    private void saveTypedFields() {
        String typed = usernameInput.getText().toString().trim();
        if (!typed.equalsIgnoreCase(settings.sleeperUsername())) {
            settings.setSleeperUsername(typed);
            leagues = savedLeagueAsList();
            form.setOptions(leaguePicker, leagues, 0);
        }
        String season = seasonInput.getText().toString().trim();
        if (season.isEmpty() || season.matches("[0-9]{4}")) {
            settings.setSeasonOverride(season);
        }
    }

    // ---- 2. Scoreboard ---------------------------------------------------------------------

    private void buildScoreboardSection() {
        form.section(R.string.section_scoreboard);
        form.button(R.string.button_start, v -> startScoreboard());
        form.button(R.string.button_stop, v -> {
            stopService(new Intent(this, OverlayService.class));
            status.setText(R.string.status_stopped);
        });
        form.button(R.string.button_toggle_overlay,
                v -> startService(OverlayService.intent(this, OverlayService.ACTION_TOGGLE_OVERLAY)));
        form.button(R.string.button_toggle_starters,
                v -> startService(OverlayService.intent(this, OverlayService.ACTION_TOGGLE_STARTERS)));
    }

    private void startScoreboard() {
        saveTypedFields();
        if (!settings.isConfigured()) {
            status.setText(R.string.status_need_league);
            return;
        }
        stopService(new Intent(this, OverlayService.class));
        startService(OverlayService.intent(this, OverlayService.ACTION_START));
        status.setText(getString(R.string.status_started, getString(R.string.config_suggested_player_app)));
    }

    // ---- 3. Look & feel --------------------------------------------------------------------

    private void buildLookSection() {
        form.section(R.string.section_look);
        AppSettings.Corner[] corners = AppSettings.Corner.values();
        List<String> cornerLabels = labels(R.string.corner_top_left, R.string.corner_top_right,
                R.string.corner_bottom_left, R.string.corner_bottom_right);
        form.choice(R.string.label_position, cornerLabels, settings.corner().ordinal(),
                i -> settings.setCorner(corners[i]));
        form.choice(R.string.label_width, formatted(WIDTHS, R.string.format_percent),
                indexOf(WIDTHS, settings.widthPercent()), i -> settings.setWidthPercent(WIDTHS[i]));
        form.choice(R.string.label_duration, plural(DURATIONS, R.plurals.format_seconds),
                AlertDuration.nearestIndex(DURATIONS, settings.alertSeconds()),
                i -> settings.setAlertSeconds(DURATIONS[i]));
        AppSettings.Animation[] animations = AppSettings.Animation.values();
        form.choice(R.string.label_animation,
                labels(R.string.animation_off, R.string.animation_reduced, R.string.animation_normal),
                settings.animation().ordinal(), i -> settings.setAnimation(animations[i]));
    }

    // ---- 4. Alerts -------------------------------------------------------------------------

    private void buildAlertsSection() {
        form.section(R.string.section_alerts);
        form.choice(R.string.label_play_alerts, labels(R.string.choice_on, R.string.choice_off),
                settings.playAlertsEnabled() ? 0 : 1, i -> settings.setPlayAlertsEnabled(i == 0));
        List<String> thresholds = new ArrayList<>();
        int thresholdIndex = 0;
        for (int i = 0; i < THRESHOLDS.length; i++) {
            thresholds.add(getString(R.string.format_points, THRESHOLDS[i]));
            if (Math.abs(THRESHOLDS[i] - settings.pointsThreshold()) < 0.01f) {
                thresholdIndex = i;
            }
        }
        form.choice(R.string.label_threshold, thresholds, thresholdIndex,
                i -> settings.setPointsThreshold(THRESHOLDS[i]));
        form.choice(R.string.label_yards, plural(YARDS, R.plurals.format_yards),
                indexOf(YARDS, settings.bigPlayYards()), i -> settings.setBigPlayYards(YARDS[i]));
        form.button(R.string.button_preview_touchdown, v -> preview(Alert.Kind.TOUCHDOWN));
        form.button(R.string.button_preview_big_play, v -> preview(Alert.Kind.BIG_RECEPTION));
        form.button(R.string.button_preview_points, v -> preview(Alert.Kind.POINTS));
    }

    private void preview(Alert.Kind kind) {
        startService(OverlayService.intent(this, OverlayService.ACTION_PREVIEW)
                .putExtra(OverlayService.EXTRA_PREVIEW_KIND, kind.name()));
        status.setText(R.string.status_preview);
    }

    // ---- 5. Remote shortcuts ---------------------------------------------------------------

    private void buildRemoteSection() {
        form.section(R.string.section_remote);
        form.button(R.string.button_enable_remote,
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        form.button(R.string.button_assign_hide, v -> learn(Shortcut.TOGGLE_OVERLAY));
        form.button(R.string.button_assign_starters, v -> learn(Shortcut.TOGGLE_STARTERS));
        form.button(R.string.button_clear_shortcuts, v -> {
            settings.clearShortcuts();
            status.setText(R.string.status_shortcuts_cleared);
        });
        form.note(getString(R.string.remote_hint));
    }

    private void learn(Shortcut shortcut) {
        settings.startLearning(shortcut, System.currentTimeMillis() + LEARN_WINDOW_MS);
        status.setText(R.string.status_press_button);
    }

    // ---- Helpers ---------------------------------------------------------------------------

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private List<String> labels(int... resIds) {
        List<String> out = new ArrayList<>();
        for (int id : resIds) {
            out.add(getString(id));
        }
        return out;
    }

    private List<String> formatted(int[] values, int formatRes) {
        List<String> out = new ArrayList<>();
        for (int value : values) {
            out.add(getString(formatRes, value));
        }
        return out;
    }

    private List<String> plural(int[] values, int pluralsRes) {
        List<String> out = new ArrayList<>();
        for (int value : values) {
            out.add(getResources().getQuantityString(pluralsRes, value, value));
        }
        return out;
    }

    private static int indexOf(int[] values, int value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == value) {
                return i;
            }
        }
        return 0;
    }
}
