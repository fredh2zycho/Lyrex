package com.redlab.lyrex;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import java.util.Random;

public class LyrexVisualizerView extends View {
    private Paint paint;
    private int[] barHeights;
    private static final int NUM_BARS = 16;
    private Random random;
    private boolean isPlaying = false;

    public LyrexVisualizerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint();
        paint.setAntiAlias(true);
        barHeights = new int[NUM_BARS];
        random = new Random();
    }

    public void setPlaying(boolean playing) {
        isPlaying = playing;
        if (playing) {
            animateBars();
        } else {
            for (int i = 0; i < NUM_BARS; i++) {
                barHeights[i] = 0;
            }
            invalidate();
        }
    }

    private void animateBars() {
        if (!isPlaying) return;

        for (int i = 0; i < NUM_BARS; i++) {
            barHeights[i] = random.nextInt(100);
        }
        invalidate();

        postDelayed(this::animateBars, 100);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        int barWidth = width / NUM_BARS;

        for (int i = 0; i < NUM_BARS; i++) {
            int barHeight = (int) (height * (barHeights[i] / 100f));
            int x = i * barWidth;

            // Draw bar segments with different colors
            int segments = 3;
            int segmentHeight = barHeight / segments;

            for (int j = 0; j < segments; j++) {
                int segY = height - (j + 1) * segmentHeight;

                if (j * segmentHeight < barHeight) {
                    if (j == 2) {
                        paint.setColor(Color.RED); // Top segment
                    } else if (j == 1) {
                        paint.setColor(Color.YELLOW); // Middle segment
                    } else {
                        paint.setColor(Color.GREEN); // Bottom segment
                    }

                    canvas.drawRect(x + 2, segY, x + barWidth - 2, segY + segmentHeight - 2, paint);
                }
            }
        }
    }
}