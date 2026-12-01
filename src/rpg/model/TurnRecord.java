package rpg.model;

import java.util.Objects;

/**
 * Kelas {@code TurnRecord} merepresentasikan catatan satu aksi giliran di dalam
 * pertarungan, dengan implementasi kontrak {@link #equals(Object)} dan
 * {@link #hashCode()} berbasis identitas tetap ({@code sequenceId}) agar aman
 * disimpan di dalam {@code Set} maupun sebagai kunci {@code Map}.
 */
public final class TurnRecord {
    private final int sequenceId;
    private final int turnNumber;
    private final String actorName;
    private final String targetName;
    private final String actionName;
    private final int damage;
    private final int targetRemainingHp;

    public TurnRecord(
        int sequenceId,
        int turnNumber,
        String actorName,
        String targetName,
        String actionName,
        int damage,
        int targetRemainingHp
    ) {
        if (sequenceId <= 0 || turnNumber < 0) {
            throw new IllegalArgumentException("Nomor urutan harus > 0 dan giliran harus >= 0");
        }
        if (actorName == null || actorName.isBlank() || targetName == null || targetName.isBlank()) {
            throw new IllegalArgumentException("Nama pelaku dan target wajib diisi");
        }
        this.sequenceId = sequenceId;
        this.turnNumber = turnNumber;
        this.actorName = actorName;
        this.targetName = targetName;
        this.actionName = (actionName != null) ? actionName : "Serangan";
        this.damage = Math.max(0, damage);
        this.targetRemainingHp = Math.max(0, targetRemainingHp);
    }

    public int getSequenceId() {
        return sequenceId;
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public String getActorName() {
        return actorName;
    }

    public String getTargetName() {
        return targetName;
    }

    public String getActionName() {
        return actionName;
    }

    public int getDamage() {
        return damage;
    }

    public int getTargetRemainingHp() {
        return targetRemainingHp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TurnRecord other)) {
            return false;
        }
        return sequenceId == other.sequenceId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sequenceId);
    }
}
