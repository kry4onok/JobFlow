package dev.kry4onok.jobflow.domain;

public enum JobPriority {
    LOW(0),
    NORMAL(50),
    HIGH(100),
    CRITICAL(200);

    private final int score;

    JobPriority(int score) {
        this.score = score;
    }

    public int score() {
        return score;
    }
}
