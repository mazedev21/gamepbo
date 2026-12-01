package rpg.exception;

/**
 * Checked exception yang dilempar ketika pemain memilih kode aksi yang tidak
 * tersedia (di luar 1 = Serangan Biasa, 2 = Skill Spesial).
 */
public class InvalidActionException extends RpgException {
    private static final long serialVersionUID = 1L;

    private final int invalidChoice;

    public InvalidActionException(int invalidChoice) {
        super("Pilihan aksi tidak valid: " + invalidChoice + " (harus 1 atau 2)");
        this.invalidChoice = invalidChoice;
    }

    public int getInvalidChoice() {
        return invalidChoice;
    }
}
