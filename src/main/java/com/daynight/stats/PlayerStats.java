package com.daynight.stats;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PlayerStats {
    private long safeSeconds;
    private long dangerSeconds;
    private long escapes;
    private long currentDangerStreak;
    private long bestDangerStreak;

    public long getSafeSeconds() { return safeSeconds; }
    public void setSafeSeconds(long safeSeconds) { this.safeSeconds = safeSeconds; }
    public long getDangerSeconds() { return dangerSeconds; }
    public void setDangerSeconds(long dangerSeconds) { this.dangerSeconds = dangerSeconds; }
    public long getEscapes() { return escapes; }
    public void setEscapes(long escapes) { this.escapes = escapes; }
    public long getCurrentDangerStreak() { return currentDangerStreak; }
    public void setCurrentDangerStreak(long currentDangerStreak) { this.currentDangerStreak = currentDangerStreak; }
    public long getBestDangerStreak() { return bestDangerStreak; }
    public void setBestDangerStreak(long bestDangerStreak) { this.bestDangerStreak = bestDangerStreak; }
}