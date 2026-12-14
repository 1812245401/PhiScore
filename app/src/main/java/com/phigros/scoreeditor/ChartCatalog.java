package com.phigros.scoreeditor;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ChartCatalog {
    private static final String[] LEVELS = {"EZ", "HD", "IN", "AT", "Legacy"};

    private final Map<String, Map<String, Double>> constants;

    private ChartCatalog(Map<String, Map<String, Double>> constants) {
        this.constants = constants;
    }

    static ChartCatalog load(Context context) throws Exception {
        Map<String, Map<String, Double>> constants = new HashMap<>();
        try (InputStream input = context.getAssets().open("difficulty.tsv");
             BufferedReader reader = new BufferedReader(
                 new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] columns = line.split("\t", -1);
                if (columns.length < 4) {
                    continue;
                }
                String chartId = columns[0].replace("\uFEFF", "").trim();
                if (chartId.isEmpty()) {
                    continue;
                }
                Map<String, Double> levels = new HashMap<>();
                for (int index = 0; index < LEVELS.length && index + 1 < columns.length; index++) {
                    String value = columns[index + 1].trim();
                    if (value.isEmpty()) {
                        continue;
                    }
                    try {
                        levels.put(LEVELS[index], Double.parseDouble(value));
                    } catch (NumberFormatException ignored) {
                        // Invalid entries are treated as unavailable instead of guessing a value.
                    }
                }
                constants.put(chartId, Collections.unmodifiableMap(levels));
            }
        }
        if (constants.isEmpty()) {
            throw new IllegalStateException("谱面定数数据为空");
        }
        return new ChartCatalog(Collections.unmodifiableMap(constants));
    }

    List<ScoreRecord> enrich(List<ScoreRecord> records) {
        for (int index = 0; index < records.size(); index++) {
            ScoreRecord record = records.get(index);
            String chartId = lookupId(record.chartId);
            if (chartId == null) {
                continue;
            }
            if ("Legacy".equalsIgnoreCase(record.difficulty)) {
                records.set(index, record.withChartData(true, false, Double.NaN, Double.NaN));
                continue;
            }
            Double constant = constants.get(chartId).get(record.difficulty);
            if (constant == null) {
                continue;
            }
            records.set(index, record.withChartData(
                true,
                true,
                constant,
                calculateSongRks(record.accuracy, constant)
            ));
        }
        return records;
    }

    private String lookupId(String chartId) {
        if (chartId == null || chartId.isEmpty()) {
            return null;
        }
        if (constants.containsKey(chartId)) {
            return chartId;
        }
        if (chartId.length() > 2) {
            String shortened = chartId.substring(0, chartId.length() - 2);
            if (constants.containsKey(shortened)) {
                return shortened;
            }
        }
        int lastDot = chartId.lastIndexOf('.');
        if (lastDot > 0) {
            String withoutArtist = chartId.substring(0, lastDot);
            if (constants.containsKey(withoutArtist)) {
                return withoutArtist;
            }
        }
        return null;
    }

    private static double calculateSongRks(double accuracy, double constant) {
        if (accuracy >= 100.0) {
            return Math.floor(constant * 100.0) / 100.0;
        }
        if (accuracy < 70.0) {
            return 0.0;
        }
        double ratio = (accuracy - 55.0) / 45.0;
        return Math.floor(constant * ratio * ratio * 100.0) / 100.0;
    }
}
