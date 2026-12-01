package com.magicboom.quest;

/**
 * One player's progress in one school's quest chain: the stage and the two counters of the current
 * trial. The counters start again at zero with each trial and only count during their own trial.
 *
 * @param kills school creatures killed during the Trial of Entry
 * @param casts casts of the school's basic spell during the Trial of Knowledge
 */
public record QuestProgress(QuestStage stage, int kills, int casts) {
    public static final QuestProgress NOT_STARTED = new QuestProgress(QuestStage.NONE, 0, 0);

    public QuestProgress {
        kills = Math.max(0, kills);
        casts = Math.max(0, casts);
    }

    /**
     * The same progress moved to the given stage, with fresh counters.
     */
    public QuestProgress startingAt(QuestStage next) {
        return new QuestProgress(next, 0, 0);
    }
}
