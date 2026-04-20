package com.redlab.lyrex;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

public class PerformanceModeActivity extends AppCompatActivity {
    private LyricDbHelper lyricDbHelper;
    private List<Lyric> performanceLyrics;
    private RecyclerView recyclerView;
    private PerformanceAdapter adapter;
    private TextView tvSetlistName, tvCurrentSong, tvEmptyState;
    private View rootLayout;

    // Auto-scroll variables
    private Timer autoScrollTimer;
    private int scrollSpeed = 3;
    private boolean isAutoScrolling = true;

    // Pinch-to-zoom variables
    private ScaleGestureDetector scaleGestureDetector;
    private float fontSize = 16f;

    // Background and color manager
    private BackgroundStyleManager styleManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_performance_mode);

        lyricDbHelper = new LyricDbHelper(this);
        styleManager = new BackgroundStyleManager(this);

        recyclerView = findViewById(R.id.performance_recycler_view);
        tvSetlistName = findViewById(R.id.tv_performance_title);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        rootLayout = findViewById(R.id.root_layout);

        // Load saved font size from SharedPreferences
        fontSize = styleManager.getSavedFontSize();

        // Load saved scroll speed from SharedPreferences
        scrollSpeed = styleManager.getSavedScrollSpeed();

        // Load saved auto-scroll state
        isAutoScrolling = styleManager.isAutoScrollEnabled();

        // Apply all saved styles
        applyBackgroundStyle();
        updateTextColors();

        // Setup pinch-to-zoom
        scaleGestureDetector = new ScaleGestureDetector(this, new ScaleListener());

        // Setup touch listener
        recyclerView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                scaleGestureDetector.onTouchEvent(event);
                return false;
            }
        });

        ImageButton btnSettings = findViewById(R.id.btn_settings);
        btnSettings.setOnClickListener(v -> showSettingsDialog());

        // Get the setlist data from intent
        Intent intent = getIntent();
        ArrayList<Integer> lyricIds = intent.getIntegerArrayListExtra("lyric_ids");
        String setlistName = intent.getStringExtra("setlist_name");

        if (setlistName != null) {
            tvSetlistName.setText(setlistName);
        } else {
            tvSetlistName.setText("Performance Mode");
        }

        if (lyricIds != null && !lyricIds.isEmpty()) {
            loadPerformanceLyrics(lyricIds);
        } else {
            showEmptyState("No songs available");
            Toast.makeText(this, "No lyrics found", Toast.LENGTH_SHORT).show();
        }

        // Start auto-scroll based on saved preference
        if (isAutoScrolling) {
            startAutoScroll(2000);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.performance_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_settings) {
            showSettingsDialog();
            return true;
        } else if (id == R.id.menu_scroll_toggle) {
            toggleAutoScroll();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void showSettingsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_performance_settings, null);
        builder.setView(dialogView);

        // Setup font size seekbar
        SeekBar seekbarFontSize = dialogView.findViewById(R.id.seekbar_font_size);
        TextView tvFontSize = dialogView.findViewById(R.id.tv_font_size);
        seekbarFontSize.setProgress((int) fontSize - 12);
        tvFontSize.setText((int) fontSize + "sp");

        seekbarFontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                fontSize = progress + 12;
                tvFontSize.setText((int) fontSize + "sp");
                styleManager.saveFontSize(fontSize); // Save to preferences
                updateFontSize();
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Setup font boldness radio group
        RadioGroup radioGroupBoldness = dialogView.findViewById(R.id.radio_group_font_boldness);
        setupFontBoldnessRadioButtons(radioGroupBoldness);

        // Setup scroll speed seekbar
        SeekBar seekbarScrollSpeed = dialogView.findViewById(R.id.seekbar_scroll_speed);
        TextView tvScrollSpeed = dialogView.findViewById(R.id.tv_scroll_speed);
        seekbarScrollSpeed.setProgress(scrollSpeed - 3); // Adjusted to match the range
        tvScrollSpeed.setText("Speed: " + scrollSpeed);

        seekbarScrollSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                scrollSpeed = progress + 3;
                tvScrollSpeed.setText("Speed: " + scrollSpeed);
                styleManager.saveScrollSpeed(scrollSpeed); // Save to preferences
                if (isAutoScrolling) {
                    stopAutoScroll();
                    startAutoScroll(0);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Setup auto-scroll switch
        SwitchCompat switchAutoScroll = dialogView.findViewById(R.id.switch_auto_scroll);
        switchAutoScroll.setChecked(isAutoScrolling);
        switchAutoScroll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isAutoScrolling = isChecked;
            styleManager.saveAutoScrollEnabled(isChecked); // Save to preferences
            if (isChecked) {
                startAutoScroll(0);
            } else {
                stopAutoScroll();
            }
        });

        // Setup background style radio group
        RadioGroup radioGroupBackground = dialogView.findViewById(R.id.radio_group_background);
        setupBackgroundRadioButtons(radioGroupBackground);

        // Setup background color radio group
        RadioGroup radioGroupBgColor = dialogView.findViewById(R.id.radio_group_bg_color);
        setupBackgroundColorRadioButtons(radioGroupBgColor);

        // Setup card color radio group
        RadioGroup radioGroupCardColor = dialogView.findViewById(R.id.radio_group_card_color);
        LinearLayout layoutCustomColor = dialogView.findViewById(R.id.layout_custom_color);
        View colorPreview = dialogView.findViewById(R.id.color_preview);
        setupCardColorRadioButtons(radioGroupCardColor, layoutCustomColor, colorPreview);

        builder.setTitle("Performance Settings");
        builder.setPositiveButton("OK", null);

        AlertDialog dialog = builder.create();
        dialog.show();
        dialog.setCanceledOnTouchOutside(true);
    }

    private void setupFontBoldnessRadioButtons(RadioGroup radioGroup) {
        BackgroundStyleManager.FontBoldness currentBoldness = styleManager.getFontBoldness();

        // Set current selection
        switch (currentBoldness) {
            case LIGHT:
                radioGroup.check(R.id.radio_light);
                break;
            case NORMAL:
                radioGroup.check(R.id.radio_normal);
                break;
            case BOLD:
                radioGroup.check(R.id.radio_bold);
                break;
        }

        // Listen for changes
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            BackgroundStyleManager.FontBoldness newBoldness = BackgroundStyleManager.FontBoldness.NORMAL;

            if (checkedId == R.id.radio_light) {
                newBoldness = BackgroundStyleManager.FontBoldness.LIGHT;
            } else if (checkedId == R.id.radio_normal) {
                newBoldness = BackgroundStyleManager.FontBoldness.NORMAL;
            } else if (checkedId == R.id.radio_bold) {
                newBoldness = BackgroundStyleManager.FontBoldness.BOLD;
            }

            styleManager.setFontBoldness(newBoldness);
            applyFontBoldness();
        });
    }

    private void setupBackgroundRadioButtons(RadioGroup radioGroup) {
        BackgroundStyleManager.BackgroundStyle currentStyle = styleManager.getBackgroundStyle();

        // Set current selection
        switch (currentStyle) {
            case SOLID:
                radioGroup.check(R.id.radio_solid);
                break;
            case GRADIENT:
                radioGroup.check(R.id.radio_gradient);
                break;
            case WAVE:
                radioGroup.check(R.id.radio_wave);
                break;
            case CURVE:
                radioGroup.check(R.id.radio_curve);
                break;
            case CIRCULAR_WAVES:
                radioGroup.check(R.id.radio_circular_waves);
                break;
            case DIAGONAL_STRIPES:
                radioGroup.check(R.id.radio_diagonal_stripes);
                break;
            case RADIAL_GRADIENT:
                radioGroup.check(R.id.radio_radial_gradient);
                break;
            case OVERLAPPING_CIRCLES:
                radioGroup.check(R.id.radio_overlapping_circles);
                break;
            case CORNER_BLEND:
                radioGroup.check(R.id.radio_corner_blend);
                break;
            case HORIZONTAL_GRADIENT:
                radioGroup.check(R.id.radio_horizontal_gradient);
                break;
            case MULTI_GRADIENT:
                radioGroup.check(R.id.radio_multi_gradient);
                break;
            case SUNSET:
                radioGroup.check(R.id.radio_sunset);
                break;
        }

        // Listen for changes
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            BackgroundStyleManager.BackgroundStyle newStyle = BackgroundStyleManager.BackgroundStyle.SOLID;

            if (checkedId == R.id.radio_solid) {
                newStyle = BackgroundStyleManager.BackgroundStyle.SOLID;
            } else if (checkedId == R.id.radio_gradient) {
                newStyle = BackgroundStyleManager.BackgroundStyle.GRADIENT;
            } else if (checkedId == R.id.radio_wave) {
                newStyle = BackgroundStyleManager.BackgroundStyle.WAVE;
            } else if (checkedId == R.id.radio_curve) {
                newStyle = BackgroundStyleManager.BackgroundStyle.CURVE;
            } else if (checkedId == R.id.radio_circular_waves) {
                newStyle = BackgroundStyleManager.BackgroundStyle.CIRCULAR_WAVES;
            } else if (checkedId == R.id.radio_diagonal_stripes) {
                newStyle = BackgroundStyleManager.BackgroundStyle.DIAGONAL_STRIPES;
            } else if (checkedId == R.id.radio_radial_gradient) {
                newStyle = BackgroundStyleManager.BackgroundStyle.RADIAL_GRADIENT;
            } else if (checkedId == R.id.radio_overlapping_circles) {
                newStyle = BackgroundStyleManager.BackgroundStyle.OVERLAPPING_CIRCLES;
            } else if (checkedId == R.id.radio_corner_blend) {
                newStyle = BackgroundStyleManager.BackgroundStyle.CORNER_BLEND;
            } else if (checkedId == R.id.radio_horizontal_gradient) {
                newStyle = BackgroundStyleManager.BackgroundStyle.HORIZONTAL_GRADIENT;
            } else if (checkedId == R.id.radio_multi_gradient) {
                newStyle = BackgroundStyleManager.BackgroundStyle.MULTI_GRADIENT;
            } else if (checkedId == R.id.radio_sunset) {
                newStyle = BackgroundStyleManager.BackgroundStyle.SUNSET;
            }

            styleManager.setBackgroundStyle(newStyle);
            applyBackgroundStyle();
        });
    }

    private void setupBackgroundColorRadioButtons(RadioGroup radioGroup) {
        BackgroundStyleManager.BackgroundColor currentColor = styleManager.getBackgroundColor();

        // Set current selection
        switch (currentColor) {
            case BLACK:
                radioGroup.check(R.id.radio_bg_black);
                break;
            case MAROON:
                radioGroup.check(R.id.radio_bg_maroon);
                break;
            case BROWN:
                radioGroup.check(R.id.radio_bg_brown);
                break;
            case GREEN:
                radioGroup.check(R.id.radio_bg_green);
                break;
            case PURPLE:
                radioGroup.check(R.id.radio_bg_purple);
                break;
            case VIOLET:
                radioGroup.check(R.id.radio_bg_violet);
                break;
            case SKYBLUE:
                radioGroup.check(R.id.radio_bg_skyblue);
                break;
        }

        // Listen for changes
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            BackgroundStyleManager.BackgroundColor newColor = BackgroundStyleManager.BackgroundColor.BLACK;

            if (checkedId == R.id.radio_bg_black) {
                newColor = BackgroundStyleManager.BackgroundColor.BLACK;
            } else if (checkedId == R.id.radio_bg_maroon) {
                newColor = BackgroundStyleManager.BackgroundColor.MAROON;
            } else if (checkedId == R.id.radio_bg_brown) {
                newColor = BackgroundStyleManager.BackgroundColor.BROWN;
            } else if (checkedId == R.id.radio_bg_green) {
                newColor = BackgroundStyleManager.BackgroundColor.GREEN;
            } else if (checkedId == R.id.radio_bg_purple) {
                newColor = BackgroundStyleManager.BackgroundColor.PURPLE;
            } else if (checkedId == R.id.radio_bg_violet) {
                newColor = BackgroundStyleManager.BackgroundColor.VIOLET;
            } else if (checkedId == R.id.radio_bg_skyblue) {
                newColor = BackgroundStyleManager.BackgroundColor.SKYBLUE;
            }

            styleManager.setBackgroundColor(newColor);
            applyBackgroundStyle();
        });
    }

    private void setupCardColorRadioButtons(RadioGroup radioGroup, LinearLayout customColorLayout, View colorPreview) {
        BackgroundStyleManager.CardColorScheme currentScheme = styleManager.getCardColorScheme();

        // Set current selection
        switch (currentScheme) {
            case MUTED:
                radioGroup.check(R.id.radio_muted);
                customColorLayout.setVisibility(View.GONE);
                break;
            case VIBRANT:
                radioGroup.check(R.id.radio_vibrant);
                customColorLayout.setVisibility(View.GONE);
                break;
            case TRANSPARENT:
                radioGroup.check(R.id.radio_transparent);
                customColorLayout.setVisibility(View.GONE);
                break;
            case CUSTOM:
                radioGroup.check(R.id.radio_custom);
                customColorLayout.setVisibility(View.VISIBLE);
                break;
        }

        // Set color preview
        colorPreview.setBackgroundColor(styleManager.getCustomColor());

        // Listen for changes
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            BackgroundStyleManager.CardColorScheme newScheme = BackgroundStyleManager.CardColorScheme.MUTED;

            if (checkedId == R.id.radio_muted) {
                newScheme = BackgroundStyleManager.CardColorScheme.MUTED;
                customColorLayout.setVisibility(View.GONE);
            } else if (checkedId == R.id.radio_vibrant) {
                newScheme = BackgroundStyleManager.CardColorScheme.VIBRANT;
                customColorLayout.setVisibility(View.GONE);
            } else if (checkedId == R.id.radio_transparent) {
                newScheme = BackgroundStyleManager.CardColorScheme.TRANSPARENT;
                customColorLayout.setVisibility(View.GONE);
            } else if (checkedId == R.id.radio_custom) {
                newScheme = BackgroundStyleManager.CardColorScheme.CUSTOM;
                customColorLayout.setVisibility(View.VISIBLE);
            }

            styleManager.setCardColorScheme(newScheme);
            applyCardColors();
        });

        // Color picker click listener
        colorPreview.setOnClickListener(v -> showColorPicker(colorPreview));
    }

    private void showColorPicker(View colorPreview) {
        final int[] colors = {
                android.graphics.Color.WHITE,
                android.graphics.Color.parseColor("#FFEBEE"),
                android.graphics.Color.parseColor("#E3F2FD"),
                android.graphics.Color.parseColor("#E8F5E9"),
                android.graphics.Color.parseColor("#FFF9C4"),
                android.graphics.Color.parseColor("#FCE4EC"),
                android.graphics.Color.parseColor("#F3E5F5"),
                android.graphics.Color.parseColor("#E0F2F1"),
                android.graphics.Color.parseColor("#FFF3E0"),
                android.graphics.Color.parseColor("#CCFFFFFF"),
                android.graphics.Color.parseColor("#99FFFFFF"),
                android.graphics.Color.parseColor("#66FFFFFF")
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Choose Card Color");

        String[] colorNames = {
                "White", "Light Red", "Light Blue", "Light Green",
                "Light Yellow", "Light Pink", "Light Purple", "Light Teal", "Light Orange",
                "Semi-Transparent (80%)", "Semi-Transparent (60%)", "Semi-Transparent (40%)"
        };

        builder.setItems(colorNames, (dialog, which) -> {
            int selectedColor = colors[which];
            styleManager.setCustomColor(selectedColor);
            colorPreview.setBackgroundColor(selectedColor);
            applyCardColors();
        });

        builder.show();
    }

    private void applyBackgroundStyle() {
        if (rootLayout != null) {
            int bgResource = styleManager.getBackgroundResource();
            if (bgResource == 0) {
                rootLayout.setBackgroundColor(styleManager.getBackgroundColorInt());
            } else {
                rootLayout.setBackgroundResource(bgResource);
            }
            updateTextColors();
        }
    }

    private void applyCardColors() {
        if (adapter != null) {
            adapter.setCardColor(styleManager.getCardColor());
            adapter.setTextColor(styleManager.getCardTextColor());
            adapter.notifyDataSetChanged();
        }
    }

    private void applyFontBoldness() {
        if (adapter != null) {
            adapter.setFontBoldness(styleManager.getFontBoldness());
            adapter.notifyDataSetChanged();
        }
    }

    private void updateTextColors() {
        int textColor = styleManager.getTextColor();

        if (tvSetlistName != null) {
            tvSetlistName.setTextColor(textColor);
        }
        if (tvEmptyState != null) {
            tvEmptyState.setTextColor(textColor);
        }

        if (adapter != null) {
            adapter.setTextColor(styleManager.getCardTextColor());
            adapter.notifyDataSetChanged();
        }
    }

    private void toggleAutoScroll() {
        if (isAutoScrolling) {
            stopAutoScroll();
        } else {
            startAutoScroll(0);
        }
        styleManager.saveAutoScrollEnabled(isAutoScrolling); // Save state
    }

    private void loadPerformanceLyrics(ArrayList<Integer> lyricIds) {
        performanceLyrics = new ArrayList<>();

        for (Integer id : lyricIds) {
            Lyric lyric = lyricDbHelper.getLyricById(id);
            if (lyric != null) {
                performanceLyrics.add(lyric);
            }
        }

        if (performanceLyrics.isEmpty()) {
            showEmptyState("No lyrics found");
            return;
        }

        tvEmptyState.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);

        float density = getResources().getDisplayMetrics().density;
        adapter = new PerformanceAdapter(this, performanceLyrics, density);

        // Apply all saved settings to the adapter
        adapter.setFontSize(fontSize);
        adapter.setCardColor(styleManager.getCardColor());
        adapter.setTextColor(styleManager.getCardTextColor());
        adapter.setFontBoldness(styleManager.getFontBoldness());

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void startAutoScroll(long delay) {
        stopAutoScroll();

        autoScrollTimer = new Timer();
        autoScrollTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                runOnUiThread(() -> {
                    if (recyclerView.canScrollVertically(1)) {
                        recyclerView.smoothScrollBy(3, scrollSpeed);
                    }
                });
            }
        }, delay, 30);
        isAutoScrolling = true;
    }

    private void stopAutoScroll() {
        if (autoScrollTimer != null) {
            autoScrollTimer.cancel();
            autoScrollTimer.purge();
            autoScrollTimer = null;
        }
        isAutoScrolling = false;
    }

    private void updateFontSize() {
        if (adapter != null) {
            adapter.setFontSize(fontSize);
            adapter.notifyDataSetChanged();
        }
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            fontSize *= detector.getScaleFactor();
            fontSize = Math.max(12f, Math.min(fontSize, 48f));
            styleManager.saveFontSize(fontSize); // Save when using pinch-to-zoom
            updateFontSize();
            return true;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleGestureDetector.onTouchEvent(event);
        return super.onTouchEvent(event);
    }

    private void showEmptyState(String message) {
        tvEmptyState.setText(message);
        tvEmptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAutoScroll();
        if (lyricDbHelper != null) {
            lyricDbHelper.close();
        }
    }
}