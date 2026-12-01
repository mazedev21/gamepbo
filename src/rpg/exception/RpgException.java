package rpg.exception;

/**
 * Kelas induk checked exception untuk seluruh kesalahan bisnis yang dapat
 * dipulihkan pada game "Hero's Regret: Rescue Gone Wrong" (Pengujian v4).
 */
public class RpgException extends Exception {
    private static final long serialVersionUID = 1L;

    public RpgException(String message) {
        super(message);
    }

    public RpgException(String message, Throwable cause) {
        super(message, cause);
    }
}
