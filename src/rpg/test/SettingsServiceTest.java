package rpg.test;

import java.util.Random;
import rpg.model.Difficulty;
import rpg.model.Monster;
import rpg.service.GameSettings;
import rpg.service.SettingsService;

/**
 * Kelas uji {@code SettingsServiceTest} memverifikasi fitur Pengaturan Tingkat
 * Kesulitan oleh aktor Pengelola Permainan (KF-03, KF-11, KF-12, dan Sub-bab 11.4 Proposal).
 */
public class SettingsServiceTest {

    private static int passedCount = 0;

    public static void main(String[] args) {
        var settings = new GameSettings();
        var service = new SettingsService(settings);

        // TC-08: Kesulitan bawaan NORMAL (1.0x), ubah ke MUDAH (0.8x) & SULIT (1.3x)
        cek(service.getCurrentDifficulty() == Difficulty.NORMAL, "Kesulitan bawaan harus NORMAL");
        cek(service.getCurrentMultiplier() == 1.0, "Multiplier NORMAL harus 1.0");

        service.changeDifficulty(Difficulty.MUDAH);
        cek(service.getCurrentDifficulty() == Difficulty.MUDAH, "Kesulitan harus berubah menjadi MUDAH");
        Monster easyMonster = new Monster("Goblin Mudah", service.getCurrentDifficulty());
        cek(easyMonster.getMaxHp() == 88, "HP Monster MUDAH harus 88 (110 * 0.8)");
        cek(easyMonster.getAttack() == 12, "Attack Monster MUDAH harus 12 (int)(16 * 0.8)");

        service.changeDifficulty(Difficulty.SULIT);
        cek(service.getCurrentDifficulty() == Difficulty.SULIT, "Kesulitan harus berubah menjadi SULIT");
        Monster hardMonster = new Monster("Goblin Sulit", service.getCurrentDifficulty());
        cek(hardMonster.getMaxHp() == 143, "HP Monster SULIT harus 143 (110 * 1.3)");
        cek(hardMonster.getAttack() == 20, "Attack Monster SULIT harus 20 (int)(16 * 1.3)");
        lulus("TC-08 Pengaturan kesulitan MUDAH/NORMAL/SULIT memengaruhi statistik Monster");

        // TC-09: Pembangkitan monster acak (KF-03) berada dalam rentang valid
        Monster rngMonster = Monster.createRandomMonster(Difficulty.NORMAL, new Random(42L));
        cek(rngMonster.getMaxHp() >= 100 && rngMonster.getMaxHp() <= 125, "HP acak NORMAL harus dalam rentang 100..125");
        cek(rngMonster.getAttack() >= 14 && rngMonster.getAttack() <= 19, "Attack acak NORMAL harus dalam rentang 14..19");
        lulus("TC-09 Pembangkitan statistik acak Monster sesuai rentang kesulitan (KF-03)");

        // TC-10: Reset ke bawaan (KF-12) dan tolak input null
        service.resetDifficulty();
        cek(service.getCurrentDifficulty() == Difficulty.NORMAL, "Reset harus mengembalikan kesulitan ke NORMAL");

        boolean tolakNull = false;
        try {
            service.changeDifficulty(null);
        } catch (IllegalArgumentException e) {
            tolakNull = true;
        }
        cek(tolakNull, "Input tingkat kesulitan null harus ditolak dengan IllegalArgumentException");
        lulus("TC-10 Reset kesulitan ke NORMAL (KF-12) & tolak input null");

        System.out.println("Semua uji SettingsService lulus (" + passedCount + "/" + passedCount + ").");
    }

    static void cek(boolean kondisi, String pesan) {
        if (!kondisi) {
            throw new AssertionError(pesan);
        }
    }

    static void lulus(String namaKasus) {
        passedCount++;
        System.out.println("[OK] " + namaKasus);
    }
}
