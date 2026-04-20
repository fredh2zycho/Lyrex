package com.redlab.lyrex;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.documentfile.provider.DocumentFile;
import java.util.Locale;

public class AudioPlayerActivity extends AppCompatActivity {
    private ImageButton btnPlayPause, btnStop, btnPrev, btnNext, btnEject;
    private Button btnShuffle, btnRepeat, btnSelectAudio;
    private TextView tvNowPlaying, tvTimeDisplay, tvBitrate, tvFrequency, tvChannels, tvStereo;
    private TextView tvStatusO, tvStatusA, tvStatusI, tvStatusD;
    private TextView imgPlayIndicator;
    private SeekBar seekBarProgress, seekBarVolume, seekBarBalance;
    private LyrexVisualizerView visualizer;

    private boolean isPlaying = false;
    private boolean isShuffle = false;
    private boolean isRepeat = false;
    private Uri audioUri;
    private Handler seekbarHandler = new Handler();
    private Handler scrollHandler = new Handler();
    private int scrollPosition = 0;

    // Service connection
    private AudioPlayerService audioService;
    private boolean isServiceBound = false;
    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            AudioPlayerService.LocalBinder binder = (AudioPlayerService.LocalBinder) service;
            audioService = binder.getService();
            isServiceBound = true;

            if (audioService.isPlaying()) {
                isPlaying = true;
                updatePlaybackUI();
                updateSeekbar();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isServiceBound = false;
            audioService = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio_player);

        Intent serviceIntent = new Intent(this, AudioPlayerService.class);
        startService(serviceIntent);
        bindService(serviceIntent, serviceConnection, BIND_AUTO_CREATE);

        setupWindowProperties();
        initializeViews();
        setupListeners();

        tvNowPlaying.setText("Ready to practice - Select an audio file");
        updateStatusLEDs();
    }

    private void setupWindowProperties() {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.x = 0;
        params.y = 100;
        params.alpha = 0.95f;

        params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH |
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;

        getWindow().setAttributes(params);
        getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    private void initializeViews() {
        btnPlayPause = findViewById(R.id.btn_play_pause);
        btnStop = findViewById(R.id.btn_stop);
        btnPrev = findViewById(R.id.btn_prev);
        btnNext = findViewById(R.id.btn_next);
        btnEject = findViewById(R.id.btn_eject);
        btnShuffle = findViewById(R.id.btn_shuffle);
        btnRepeat = findViewById(R.id.btn_repeat);
        btnSelectAudio = findViewById(R.id.btn_select_audio);

        tvNowPlaying = findViewById(R.id.tv_now_playing);
        tvTimeDisplay = findViewById(R.id.tv_time_display);
        tvBitrate = findViewById(R.id.tv_bitrate);
        tvFrequency = findViewById(R.id.tv_frequency);
        tvChannels = findViewById(R.id.tv_channels);
        tvStereo = findViewById(R.id.tv_stereo);

        tvStatusO = findViewById(R.id.tv_status_o);
        tvStatusA = findViewById(R.id.tv_status_a);
        tvStatusI = findViewById(R.id.tv_status_i);
        tvStatusD = findViewById(R.id.tv_status_d);

        imgPlayIndicator = findViewById(R.id.img_play_indicator);

        seekBarProgress = findViewById(R.id.seekbar_progress);
        seekBarVolume = findViewById(R.id.seekbar_volume);
        seekBarBalance = findViewById(R.id.seekbar_balance);

        visualizer = findViewById(R.id.visualizer);

        seekBarProgress.setEnabled(false);
    }

    private void setupListeners() {
        findViewById(R.id.btn_close).setOnClickListener(v -> {
            stopPlayback();
            finish();
        });

        findViewById(R.id.btn_minimize).setOnClickListener(v -> minimizePlayer());

        btnSelectAudio.setOnClickListener(v -> openAudioFilePicker());
        btnEject.setOnClickListener(v -> openAudioFilePicker());

        btnPlayPause.setOnClickListener(v -> togglePlayPause());

        btnStop.setOnClickListener(v -> {
            stopAudio();
        });

        btnPrev.setOnClickListener(v -> skipBackward());
        btnNext.setOnClickListener(v -> skipForward());

        btnShuffle.setOnClickListener(v -> {
            isShuffle = !isShuffle;
            updateShuffleButton();
            Toast.makeText(this, "Shuffle " + (isShuffle ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        });

        btnRepeat.setOnClickListener(v -> {
            isRepeat = !isRepeat;
            updateRepeatButton();
            Toast.makeText(this, "Repeat " + (isRepeat ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        });

        seekBarProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && isServiceBound && audioService != null) {
                    audioService.seekTo(progress);
                    updateTimeDisplay(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekBarVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && isServiceBound && audioService != null) {
                    float volume = progress / 100f;
                    audioService.setVolume(volume);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        View container = findViewById(R.id.player_container);
        if (container != null) {
            container.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_OUTSIDE) {
                    minimizePlayer();
                    return true;
                }
                return false;
            });
        }
    }

    private void togglePlayPause() {
        if (audioUri == null) {
            Toast.makeText(this, "Please select an audio file first", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isPlaying) {
            pauseAudio();
        } else {
            playAudio();
        }
    }

    private void stopAudio() {
        if (isServiceBound && audioService != null) {
            audioService.stopAudio();
            isPlaying = false;
            updatePlaybackUI();
            seekBarProgress.setProgress(0);
            tvTimeDisplay.setText("00:00");
        }
    }

    private void skipBackward() {
        if (isServiceBound && audioService != null) {
            int newPosition = audioService.getCurrentPosition() - 10000;
            newPosition = Math.max(0, newPosition);
            audioService.seekTo(newPosition);
            seekBarProgress.setProgress(newPosition);
        }
    }

    private void skipForward() {
        if (isServiceBound && audioService != null) {
            int newPosition = audioService.getCurrentPosition() + 10000;
            int duration = audioService.getDuration();
            if (duration > 0) {
                newPosition = Math.min(newPosition, duration);
            }
            audioService.seekTo(newPosition);
            seekBarProgress.setProgress(newPosition);
        }
    }

    private void updateShuffleButton() {
        if (isShuffle) {
            btnShuffle.setTextColor(Color.parseColor("#FFFF00"));
        } else {
            btnShuffle.setTextColor(Color.parseColor("#00FF00"));
        }
    }

    private void updateRepeatButton() {
        if (isRepeat) {
            btnRepeat.setTextColor(Color.parseColor("#FFFF00"));
        } else {
            btnRepeat.setTextColor(Color.parseColor("#00FF00"));
        }
    }

    private void minimizePlayer() {
        finish();
    }

    private void stopPlayback() {
        if (isServiceBound && audioService != null) {
            audioService.stopAudio();
        }
        isPlaying = false;
    }

    private void openAudioFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        startActivityForResult(intent, 1);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1 && resultCode == RESULT_OK && data != null) {
            audioUri = data.getData();
            if (audioUri != null) {
                String fileName = "Selected audio";
                DocumentFile documentFile = DocumentFile.fromSingleUri(this, audioUri);
                if (documentFile != null && documentFile.getName() != null) {
                    fileName = documentFile.getName();
                }

                tvNowPlaying.setText(fileName);
                seekBarProgress.setEnabled(true);
                btnPlayPause.setEnabled(true);

                // Extract audio metadata
                extractAudioMetadata(audioUri);

                // Start scrolling text
                startTextScroll();

                Toast.makeText(this, "Audio file loaded", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void extractAudioMetadata(Uri uri) {
        try {
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            retriever.setDataSource(this, uri);

            // Get bitrate
            String bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
            if (bitrate != null) {
                int bitrateKbps = Integer.parseInt(bitrate) / 1000;
                tvBitrate.setText(bitrateKbps + " kbps");
            }

            // Get sample rate
            String sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE);
            if (sampleRate != null) {
                int sampleRateKhz = Integer.parseInt(sampleRate) / 1000;
                tvFrequency.setText(sampleRateKhz + " kHz");
            }

            // Get number of channels (this might not be available on all devices)
            // For simplicity, we'll show both mono and stereo options
            tvChannels.setText("mono");
            tvStereo.setText("stereo");

            retriever.release();
        } catch (Exception e) {
            e.printStackTrace();
            // Set default values
            tvBitrate.setText("128 kbps");
            tvFrequency.setText("44 kHz");
        }
    }

    private void startTextScroll() {
        scrollHandler.removeCallbacksAndMessages(null);
        scrollPosition = 0;
        scrollText();
    }

    private void scrollText() {
        String text = tvNowPlaying.getText().toString();
        if (text.length() > 40) { // Only scroll if text is long
            scrollPosition++;
            if (scrollPosition > text.length()) {
                scrollPosition = 0;
            }

            String scrolledText = text.substring(scrollPosition) + " *** " + text.substring(0, scrollPosition);
            tvNowPlaying.setText(scrolledText);

            scrollHandler.postDelayed(this::scrollText, 200);
        }
    }

    private void playAudio() {
        if (isServiceBound && audioService != null && audioUri != null) {
            audioService.playAudio(audioUri.toString());
            isPlaying = true;
            updatePlaybackUI();
            updateSeekbar();

            new Handler().postDelayed(() -> {
                if (isServiceBound && audioService != null) {
                    seekBarProgress.setMax(audioService.getDuration());
                }
            }, 1000);
        }
    }

    private void pauseAudio() {
        if (isServiceBound && audioService != null) {
            audioService.pauseAudio();
            isPlaying = false;
            updatePlaybackUI();
        }
    }

    private void updateSeekbar() {
        if (isServiceBound && audioService != null && audioService.isPlaying()) {
            int currentPosition = audioService.getCurrentPosition();
            seekBarProgress.setProgress(currentPosition);
            updateTimeDisplay(currentPosition);
            seekbarHandler.postDelayed(this::updateSeekbar, 1000);
        }
    }

    private void updateTimeDisplay(int milliseconds) {
        int minutes = (milliseconds / 1000) / 60;
        int seconds = (milliseconds / 1000) % 60;
        tvTimeDisplay.setText(String.format(Locale.US, "%02d:%02d", minutes, seconds));
    }

    private void updatePlaybackUI() {
        if (isPlaying) {
            imgPlayIndicator.setVisibility(View.VISIBLE);
            visualizer.setPlaying(true);
            updateStatusLEDs();
        } else {
            imgPlayIndicator.setVisibility(View.GONE);
            visualizer.setPlaying(false);
            updateStatusLEDs();
        }
    }

    private void updateStatusLEDs() {
        // O A I D status indicators
        if (isPlaying) {
            tvStatusO.setBackgroundResource(R.drawable.led_on); // O = Open/Playing
            tvStatusA.setBackgroundResource(R.drawable.led_off);
            tvStatusI.setBackgroundResource(R.drawable.led_off);
            tvStatusD.setBackgroundResource(R.drawable.led_off);
        } else {
            tvStatusO.setBackgroundResource(R.drawable.led_off);
            tvStatusA.setBackgroundResource(R.drawable.led_off);
            tvStatusI.setBackgroundResource(R.drawable.led_off);
            tvStatusD.setBackgroundResource(R.drawable.led_off);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_OUTSIDE) {
            minimizePlayer();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        minimizePlayer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isServiceBound) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }
        seekbarHandler.removeCallbacksAndMessages(null);
        scrollHandler.removeCallbacksAndMessages(null);
    }
}