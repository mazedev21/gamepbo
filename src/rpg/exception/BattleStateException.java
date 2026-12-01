package rpg.exception;

/**
 * Checked exception yang dilempar ketika aksi pertarungan dicoba pada kondisi
 * status pertarungan tidak valid (misalnya karakter sudah tumbang / HP = 0).
 */
public class BattleStateException extends RpgException {
    private static final long serialVersionUID = 1L;

    private final String characterName;
    private final int currentHp;

    public BattleStateException(String message, String characterName, int currentHp) {
        super(message);
        this.characterName = characterName;
        this.currentHp = currentHp;
    }

    public String getCharacterName() {
        return characterName;
    }

    public int getCurrentHp() {
        return currentHp;
    }
}
