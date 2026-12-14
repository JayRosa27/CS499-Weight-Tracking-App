package com.jrosales.weighttrackingapp.model;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

/*
 * Projects a recorded weight trend using linear regression.
 *
 * This is a mathematical extrapolation, not a guaranteed outcome
 * or a recommended goal weight.
 */
public final class WeightTrendPredictor {

    private static final double KG_PER_LB = 0.45359237;
    private static final long DAY_MS = 86_400_000L;

    private static final int MIN_RECORDING_DAYS = 6;
    private static final int MAX_GAP_DAYS = 45;
    private static final int MAX_RECENCY_DAYS = 30;

    private WeightTrendPredictor() {
    }

    /*
     * Values returned to the screen.
     * "Fitted today" is the trend line's estimate, not a measurement.
     */
    public static final class Result {

        public final String unit;
        public final int recordingDays;
        public final double changePerDay;
        public final double fittedWeightToday;
        public final double projectedWeight;
        public final double projectedChange;

        private Result(
                String unit,
                int recordingDays,
                double changePerDay,
                double fittedWeightToday,
                double projectedWeight
        ) {
            this.unit = unit;
            this.recordingDays = recordingDays;
            this.changePerDay = changePerDay;
            this.fittedWeightToday = fittedWeightToday;
            this.projectedWeight = projectedWeight;
            this.projectedChange =
                    projectedWeight - fittedWeightToday;
        }
    }

    // Calculates a running average for readings on the same date.
    private static final class DailyAverage {

        private int count;
        private double mean;

        private void add(double weight) {
            count++;
            mean += (weight - mean) / count;
        }
    }

    /*
     * todayText and targetDateText must use MM/DD/YYYY.
     *
     * Passing today's date as an argument makes the algorithm
     * repeatable in tests rather than relying on the system clock.
     */
    public static Result predict(
            List<Entry> entries,
            String todayText,
            String targetDateText,
            String selectedUnit
    ) {
        if (entries == null) {
            throw new IllegalArgumentException(
                    "Weight history is required."
            );
        }

        String unit = normalizeUnit(selectedUnit);
        Date today = parseDate(todayText);
        Date targetDate = parseDate(targetDateText);

        if (!targetDate.after(today)) {
            throw new IllegalArgumentException(
                    "Choose a date after today."
            );
        }

        /*
         * TreeMap keeps dates in chronological order.
         * Each date maps to the average weight recorded that day.
         */
        TreeMap<Long, DailyAverage> dailyWeights = new TreeMap<>();

        for (Entry entry : entries) {
            if (entry == null) {
                throw new IllegalArgumentException(
                        "History contains a missing entry."
                );
            }

            Date date = parseDate(entry.date);

            if (date.after(today)) {
                throw new IllegalArgumentException(
                        "History contains an entry dated after today."
                );
            }

            double weight = convertWeight(
                    entry.weight,
                    entry.unit,
                    unit
            );

            long dateKey = date.getTime();
            DailyAverage dailyAverage = dailyWeights.get(dateKey);

            if (dailyAverage == null) {
                dailyAverage = new DailyAverage();
                dailyWeights.put(dateKey, dailyAverage);
            }

            dailyAverage.add(weight);
        }

        if (dailyWeights.size() < MIN_RECORDING_DAYS) {
            throw new IllegalArgumentException(
                    "Record weights on at least six different dates."
            );
        }

        long firstDate = dailyWeights.firstKey();
        long lastDate = dailyWeights.lastKey();

        // Require three calendar months between first and last entries.
        Calendar minimumEnd = Calendar.getInstance(
                TimeZone.getTimeZone("UTC"),
                Locale.US
        );

        minimumEnd.setTimeInMillis(firstDate);
        minimumEnd.add(Calendar.MONTH, 3);

        if (lastDate < minimumEnd.getTimeInMillis()) {
            throw new IllegalArgumentException(
                    "Your entries must span at least three months."
            );
        }

        if (daysBetween(lastDate, today.getTime()) > MAX_RECENCY_DAYS) {
            throw new IllegalArgumentException(
                    "Add a recent weight entry before projecting."
            );
        }

        // Check that readings are distributed through the history.
        Long previousDate = null;

        for (Long date : dailyWeights.keySet()) {
            if (previousDate != null
                    && daysBetween(previousDate, date) > MAX_GAP_DAYS) {
                throw new IllegalArgumentException(
                        "History has a gap longer than 45 days. "
                                + "More consistent records are needed."
                );
            }

            previousDate = date;
        }

        /*
         * x = days since the first recording date.
         * y = average weight for that recording date.
         */
        ArrayList<Double> days = new ArrayList<>();
        ArrayList<Double> weights = new ArrayList<>();

        double meanX = 0.0;
        double meanY = 0.0;
        int count = 0;

        for (Map.Entry<Long, DailyAverage> item
                : dailyWeights.entrySet()) {

            double x = daysBetween(firstDate, item.getKey());
            double y = item.getValue().mean;

            days.add(x);
            weights.add(y);

            count++;
            meanX += (x - meanX) / count;
            meanY += (y - meanY) / count;
        }

        /*
         * Least-squares slope:
         * sum((x - meanX) * (y - meanY))
         * divided by sum((x - meanX)^2).
         */
        double numerator = 0.0;
        double denominator = 0.0;

        for (int i = 0; i < days.size(); i++) {
            double differenceX = days.get(i) - meanX;
            double differenceY = weights.get(i) - meanY;

            numerator += differenceX * differenceY;
            denominator += differenceX * differenceX;
        }

        if (denominator == 0.0) {
            throw new IllegalArgumentException(
                    "Entries must cover different dates."
            );
        }

        double slope = numerator / denominator;

        double todayX = daysBetween(firstDate, today.getTime());
        double targetX = daysBetween(firstDate, targetDate.getTime());

        // Centered line equation avoids needing a separate intercept.
        double fittedToday = meanY + slope * (todayX - meanX);
        double projected = meanY + slope * (targetX - meanX);

        if (!isPositiveFinite(fittedToday)
                || !isPositiveFinite(projected)) {
            throw new IllegalArgumentException(
                    "This trend cannot produce a usable projection "
                            + "for the selected date."
            );
        }

        return new Result(
                unit,
                dailyWeights.size(),
                slope,
                fittedToday,
                projected
        );
    }

    private static double daysBetween(long start, long end) {
        return (end - start) / (double) DAY_MS;
    }

    private static boolean isPositiveFinite(double value) {
        return value > 0
                && !Double.isNaN(value)
                && !Double.isInfinite(value);
    }

    private static double convertWeight(
            double weight,
            String originalUnit,
            String selectedUnit
    ) {
        if (!isPositiveFinite(weight)) {
            throw new IllegalArgumentException(
                    "Weights must be positive, finite numbers."
            );
        }

        String original = normalizeUnit(originalUnit);

        double converted = weight;

        if (!original.equals(selectedUnit)) {
            converted = "lb".equals(original)
                    ? weight * KG_PER_LB
                    : weight / KG_PER_LB;
        }

        if (!isPositiveFinite(converted)) {
            throw new IllegalArgumentException(
                    "The converted weight is outside the supported range."
            );
        }

        return converted;
    }

    private static String normalizeUnit(String unit) {
        if (unit == null) {
            throw new IllegalArgumentException("A unit is required.");
        }

        String normalized = unit.trim().toLowerCase(Locale.ROOT);

        if ("lbs".equals(normalized)) {
            normalized = "lb";
        }

        if (!"lb".equals(normalized) && !"kg".equals(normalized)) {
            throw new IllegalArgumentException("Use lb or kg.");
        }

        return normalized;
    }

    private static Date parseDate(String text) {
        if (text == null
                || !text.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "Dates must use MM/DD/YYYY."
            );
        }

        SimpleDateFormat format =
                new SimpleDateFormat("MM/dd/yyyy", Locale.US);

        format.setLenient(false);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));

        ParsePosition position = new ParsePosition(0);
        Date date = format.parse(text, position);

        if (date == null || position.getIndex() != text.length()) {
            throw new IllegalArgumentException(
                    "Invalid calendar date: " + text
            );
        }

        return date;
    }
}
