package com.phigros.scoreeditor;

import java.util.Locale;

public final class ScoreRecord {
    public final String key;
    public final String chartId;
    public final String song;
    public final String artist;
    public final String difficulty;
    public final int score;
    public final double accuracy;
    public final int fc;
    public final String rawValue;
    public final boolean chartMatched;
    public final boolean rksEligible;
    public final double chartConstant;
    public final double songRks;

    public ScoreRecord(
        String key,
        String chartId,
        String song,
        String artist,
        String difficulty,
        int score,
        double accuracy,
        int fc,
        String rawValue
    ) {
        this(
            key,
            chartId,
            song,
            artist,
            difficulty,
            score,
            accuracy,
            fc,
            rawValue,
            false,
            false,
            Double.NaN,
            Double.NaN
        );
    }

    public ScoreRecord(
        String key,
        String chartId,
        String song,
        String artist,
        String difficulty,
        int score,
        double accuracy,
        int fc,
        String rawValue,
        boolean chartMatched,
        boolean rksEligible,
        double chartConstant,
        double songRks
    ) {
        this.key = key;
        this.chartId = chartId;
        this.song = song;
        this.artist = artist;
        this.difficulty = difficulty;
        this.score = score;
        this.accuracy = accuracy;
        this.fc = fc;
        this.rawValue = rawValue;
        this.chartMatched = chartMatched;
        this.rksEligible = rksEligible;
        this.chartConstant = chartConstant;
        this.songRks = songRks;
    }

    public ScoreRecord withChartData(boolean matched, boolean eligible, double constant, double rks) {
        return new ScoreRecord(
            key,
            chartId,
            song,
            artist,
            difficulty,
            score,
            accuracy,
            fc,
            rawValue,
            matched,
            eligible,
            constant,
            rks
        );
    }

    public boolean isAllPerfect() {
        return fc == 1 && score == 1000000 && accuracy >= 100.0;
    }

    public String statusLabel() {
        if (isAllPerfect()) {
            return "全 Perfect（AP）";
        }
        return fc == 1 ? "全连（FC）" : "普通成绩";
    }

    public String scoreText() {
        return String.format(Locale.US, "%,d", score);
    }

    public String accuracyText() {
        String value = String.format(Locale.US, "%.4f", accuracy);
        while (value.endsWith("0") && value.length() - value.indexOf('.') > 3) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "%";
    }

    public String chartConstantText() {
        return chartMatched
            ? String.format(Locale.US, "%.1f", chartConstant)
            : "暂无";
    }

    public String songRksText() {
        if (!chartMatched) {
            return "RKS 暂无";
        }
        if (!rksEligible) {
            return "RKS 不计";
        }
        return String.format(Locale.US, "RKS %.2f", songRks);
    }

    public String searchText() {
        return (song + " " + artist + " " + difficulty).toLowerCase(Locale.ROOT);
    }
}
