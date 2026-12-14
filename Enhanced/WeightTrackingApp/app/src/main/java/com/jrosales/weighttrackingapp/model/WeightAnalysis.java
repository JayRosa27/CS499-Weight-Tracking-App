package com.jrosales.weighttrackingapp.model;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/*
 * Processes weight entries independently of Android screens.
 * This makes the algorithm easier to test.
 */
public final class WeightAnalysis {

    private static final double KG_PER_LB = 0.45359237;

    private WeightAnalysis() {
    }

    /*
     * Stores the results of one analysis.
     *
     * averageWeight is null when no entries match.
     * weightChange is null when there is no change across dates
     * to calculate, such as a single matching entry.
     */
    public static final class Result {

        public final List<Entry> entries;
        public final String unit;
        public final Double averageWeight;
        public final Double weightChange;

        private Result(
                List<Entry> entries,
                String unit,
                Double averageWeight,
                Double weightChange
        ) {
            this.entries = entries;
            this.unit = unit;
            this.averageWeight = averageWeight;
            this.weightChange = weightChange;
        }
    }

    /*
     * Pairs an entry with its parsed date.
     * Dates are parsed once rather than during every comparison.
     */
    private static final class DatedEntry {

        private final Entry entry;
        private final Date date;

        private DatedEntry(Entry entry, Date date) {
            this.entry = entry;
            this.date = date;
        }
    }

    /*
     * Dates use MM/DD/YYYY.
     *
     * Pass null for BOTH dates to analyze all history.
     * Otherwise, supply both a start date and an end date.
     */
    public static Result analyze(
            List<Entry> source,
            String startDateText,
            String endDateText,
            String selectedUnit
    ) {
        if (source == null) {
            throw new IllegalArgumentException(
                    "The entry list cannot be null."
            );
        }

        String targetUnit = normalizeUnit(selectedUnit);

        Date startDate = null;
        Date endDate = null;

        if (startDateText != null || endDateText != null) {
            if (startDateText == null || endDateText == null) {
                throw new IllegalArgumentException(
                        "Select both a start date and an end date."
                );
            }

            startDate = parseDate(startDateText);
            endDate = parseDate(endDateText);

            if (startDate.after(endDate)) {
                throw new IllegalArgumentException(
                        "The start date must not be after the end date."
                );
            }
        }

        ArrayList<DatedEntry> matches = new ArrayList<>();

        // Step 1: Filter entries and convert matching weights.
        for (Entry original : source) {
            if (original == null) {
                throw new IllegalArgumentException(
                        "The list contains a missing entry."
                );
            }

            Date entryDate = parseDate(original.date);

            // Inclusive range: entries on either boundary are included.
            if (startDate != null
                    && (entryDate.before(startDate)
                    || entryDate.after(endDate))) {
                continue;
            }

            double convertedWeight = convertWeight(
                    original.weight,
                    original.unit,
                    targetUnit
            );

            // Create a copy so the saved/original entry is unchanged.
            Entry copy = new Entry(
                    original.id,
                    original.date,
                    convertedWeight,
                    targetUnit
            );

            matches.add(new DatedEntry(copy, entryDate));
        }

        // Step 2: Sort by date, then ID for entries on the same date.
        matches.sort(
                Comparator.comparing((DatedEntry item) -> item.date)
                        .thenComparingInt(item -> item.entry.id)
        );

        ArrayList<Entry> sortedEntries = new ArrayList<>();

        // Step 3: Calculate the mean while collecting sorted entries.
        double average = 0.0;
        int count = 0;

        for (DatedEntry item : matches) {
            sortedEntries.add(item.entry);
            count++;

            // Running average avoids accumulating a potentially large sum.
            average += (item.entry.weight - average) / count;
        }

        if (sortedEntries.isEmpty()) {
            return new Result(
                    sortedEntries,
                    targetUnit,
                    null,
                    null
            );
        }

        Double change = null;

        DatedEntry earliest = matches.get(0);
        DatedEntry latest = matches.get(matches.size() - 1);

        /*
         * Calculate change only when entries span different dates.
         * Several records on one date do not show change over time.
         */
        if (earliest.date.before(latest.date)) {
            change = latest.entry.weight - earliest.entry.weight;
        }

        return new Result(
                sortedEntries,
                targetUnit,
                average,
                change
        );
    }

    /*
     * Converts pounds and kilograms without rounding intermediate values.
     * Round only when displaying the result.
     */
    private static double convertWeight(
            double weight,
            String originalUnit,
            String targetUnit
    ) {
        if (Double.isNaN(weight)
                || Double.isInfinite(weight)
                || weight <= 0) {
            throw new IllegalArgumentException(
                    "Entries must contain positive, finite weights."
            );
        }

        String sourceUnit = normalizeUnit(originalUnit);

        double converted;

        if (sourceUnit.equals(targetUnit)) {
            converted = weight;
        } else if ("lb".equals(sourceUnit)) {
            converted = weight * KG_PER_LB;
        } else {
            converted = weight / KG_PER_LB;
        }

        if (Double.isInfinite(converted) || converted <= 0) {
            throw new IllegalArgumentException(
                    "The weight cannot be represented in the selected unit."
            );
        }

        return converted;
    }

    private static String normalizeUnit(String unit) {
        if (unit == null) {
            throw new IllegalArgumentException("A weight unit is required.");
        }

        String normalized = unit.trim().toLowerCase(Locale.ROOT);

        // Accept the older spelling mentioned in the Entry class.
        if ("lbs".equals(normalized)) {
            normalized = "lb";
        }

        if (!"lb".equals(normalized) && !"kg".equals(normalized)) {
            throw new IllegalArgumentException(
                    "The weight unit must be lb or kg."
            );
        }

        return normalized;
    }

    /*
     * Rejects impossible dates and requires the complete MM/DD/YYYY format.
     * UTC keeps date-only comparisons independent of daylight-saving changes.
     */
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
