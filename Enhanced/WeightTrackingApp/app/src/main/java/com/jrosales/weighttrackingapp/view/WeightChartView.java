package com.jrosales.weighttrackingapp.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import com.jrosales.weighttrackingapp.model.Entry;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/*
 * Draws recorded weights as a line graph.
 *
 * HomeActivity supplies entries that are already sorted
 * by date and converted to one unit.
 */
public class WeightChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();

    private final List<Double> dates = new ArrayList<>();
    private final List<Double> weights = new ArrayList<>();

    private String firstDate = "";
    private String lastDate = "";
    private String unit = "lb";
    private String emptyMessage =
            "Add a weight entry to see your progress.";

    public WeightChartView(Context context) {
        super(context);

        setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_YES
        );
        setContentDescription(emptyMessage);
    }

    /*
     * Copies the values needed for drawing.
     * Database entries are not changed.
     */
    public void setEntries(List<Entry> entries, String selectedUnit) {
        dates.clear();
        weights.clear();
        unit = selectedUnit;

        SimpleDateFormat format =
                new SimpleDateFormat("MM/dd/yyyy", Locale.US);

        format.setLenient(false);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));

        for (Entry entry : entries) {
            ParsePosition position = new ParsePosition(0);
            Date date = format.parse(entry.date, position);

            if (date == null
                    || position.getIndex() != entry.date.length()) {
                throw new IllegalArgumentException(
                        "Invalid entry date: " + entry.date
                );
            }

            dates.add((double) date.getTime());
            weights.add(entry.weight);
        }

        if (!entries.isEmpty()) {
            firstDate = entries.get(0).date;
            lastDate = entries.get(entries.size() - 1).date;

            setContentDescription(
                    "Recorded weight chart. "
                            + entries.size() + " entries from "
                            + firstDate + " to " + lastDate
                            + ". Latest weight: "
                            + String.format(
                            Locale.getDefault(),
                            "%.1f %s",
                            weights.get(weights.size() - 1),
                            unit
                    )
            );
        } else {
            emptyMessage = "Add a weight entry to see your progress.";
            setContentDescription(emptyMessage);
        }

        // Ask Android to redraw the graph with the new values.
        invalidate();
    }

    public void showMessage(String message) {
        dates.clear();
        weights.clear();
        emptyMessage = message;
        setContentDescription(message);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(sp(11));
        paint.setStrokeWidth(dp(1));

        if (weights.isEmpty()) {
            paint.setColor(Color.rgb(88, 105, 101));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(sp(12));

            canvas.drawText(
                    emptyMessage,
                    getWidth() / 2f,
                    getHeight() / 2f,
                    paint
            );
            return;
        }

        double minimum = weights.get(0);
        double maximum = weights.get(0);

        for (double weight : weights) {
            minimum = Math.min(minimum, weight);
            maximum = Math.max(maximum, weight);
        }

        // Padding keeps points away from the chart's top and bottom.
        double padding = Math.max((maximum - minimum) * 0.1, 1.0);
        minimum -= padding;
        maximum += padding;

        String maximumLabel = formatWeight(maximum);
        String minimumLabel = formatWeight(minimum);

        float labelWidth = Math.max(
                paint.measureText(maximumLabel),
                paint.measureText(minimumLabel)
        );

        float left = labelWidth + dp(10);
        float right = getWidth() - dp(8);
        float top = dp(28);
        float bottom = getHeight() - dp(32);

        if (right <= left || bottom <= top) {
            return;
        }

        // Unit label above the vertical axis.
        paint.setColor(Color.rgb(88, 105, 101));
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(unit, 0, dp(14), paint);

        // Draw three horizontal grid lines and their weight labels.
        for (int i = 0; i < 3; i++) {
            float fraction = i / 2f;
            float y = top + fraction * (bottom - top);

            paint.setColor(Color.rgb(220, 229, 226));
            canvas.drawLine(left, y, right, y, paint);

            double value = maximum - fraction * (maximum - minimum);

            paint.setColor(Color.rgb(88, 105, 101));
            paint.setTextAlign(Paint.Align.RIGHT);

            canvas.drawText(
                    formatWeight(value),
                    left - dp(8),
                    y + sp(4),
                    paint
            );
        }

        double start = dates.get(0);
        double end = dates.get(dates.size() - 1);

        line.reset();

        for (int i = 0; i < weights.size(); i++) {
            float x = getXPosition(dates.get(i), start, end, left, right);
            float y = getYPosition(
                    weights.get(i), minimum, maximum, top, bottom
            );

            if (i == 0) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
        }

        paint.setColor(Color.rgb(23, 107, 97));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2.5f));
        canvas.drawPath(line, paint);

        // Draw a dot for each recorded weight, including a lone entry.
        paint.setStyle(Paint.Style.FILL);

        for (int i = 0; i < weights.size(); i++) {
            float x = getXPosition(dates.get(i), start, end, left, right);
            float y = getYPosition(
                    weights.get(i), minimum, maximum, top, bottom
            );

            canvas.drawCircle(x, y, dp(4), paint);
        }

        // Dates are spaced according to actual elapsed time.
        paint.setColor(Color.rgb(88, 105, 101));

        if (start == end) {
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(
                    firstDate,
                    (left + right) / 2f,
                    bottom + dp(22),
                    paint
            );
        } else {
            paint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(firstDate, left, bottom + dp(22), paint);

            paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(lastDate, right, bottom + dp(22), paint);
        }
    }

    private float getXPosition(
            double date, double start, double end,
            float left, float right
    ) {
        if (start == end) {
            return (left + right) / 2f;
        }

        return left + (float) ((date - start) / (end - start))
                * (right - left);
    }

    private float getYPosition(
            double weight, double minimum, double maximum,
            float top, float bottom
    ) {
        return bottom - (float) ((weight - minimum) / (maximum - minimum))
                * (bottom - top);
    }

    private String formatWeight(double weight) {
        return String.format(Locale.getDefault(), "%.1f", weight);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
