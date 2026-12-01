package rpg.test;

import java.util.Random;
import rpg.exception.InvalidActionException;
import rpg.exception.RpgException;
import rpg.model.Character;
import rpg.model.Difficulty;
import rpg.model.Mage;
import rpg.model.Monster;
import rpg.model.Warrior;
import rpg.service.BattleService;
import rpg.skill.Skill;
import rpg.ui.BattleDisplay;

/**
 * Kelas uji {@code BattleServiceTest} memverifikasi fitur Pertarungan RPG,
 * partisi & nilai batas, penerapan keempat pilar PBO, serta kebutuhan nonfungsional.
 */
public class BattleServiceTest {

    private static int passedCount = 0;

    public static void main(String[] args) throws RpgException {
        BattleDisplay silentDisplay = new BattleDisplay() {
            @Override
            public void showMessage(String m) {}

            @Override
            public void showHpBar(rpg.model.Character c) {}

            @Override
            public void showSummary(int t, int d, boolean w) {}
        };

        // TC-01: Power Strike Warrior memberi 40 damage, HP Goblin 110 -> 70
        var svc = new BattleService(silentDisplay);
        var hero = new Warrior("Andi");
        var monster = new Monster("Goblin", Difficulty.NORMAL);
        int dmg = svc.executePlayerAction(hero, monster, 2);
        cek(dmg == 40, "Power Strike harus memberi 40 damage");
        cek(monster.getHp() == 70, "HP Goblin harus tersisa 70");
        cek(svc.getTurns() == 1, "Jumlah giliran harus bertambah menjadi 1");
        cek(svc.getTotalPlayerDamage() == 40, "Total damage pemain harus tercatat 40");
        lulus("TC-01 Power Strike Warrior (40 dmg, HP Goblin 110 -> 70)");

        // TC-02: Serangan biasa Warrior memberi 20 damage, HP Goblin 70 -> 50
        int basicDmg = svc.executePlayerAction(hero, monster, 1);
        cek(basicDmg == 20, "Serangan biasa Warrior harus memberi 20 damage");
        cek(monster.getHp() == 50, "HP Goblin harus tersisa 50");
        cek(svc.getTurns() == 2, "Jumlah giliran harus bertambah menjadi 2");
        cek(svc.getTotalPlayerDamage() == 60, "Total damage pemain harus terakumulasi 60");
        lulus("TC-02 Serangan biasa Warrior (20 dmg, akumulasi 60 dmg)");

        // TC-03: Pilihan aksi tidak valid (batas bawah 0 & partisi 9) ditolak
        for (int invalidChoice : new int[]{0, 9}) {
            boolean gagalSesuaiAturan = false;
            try {
                svc.executePlayerAction(hero, monster, invalidChoice);
            } catch (InvalidActionException e) {
                cek(e.getInvalidChoice() == invalidChoice, "Exception harus menyimpan pilihan tidak valid");
                gagalSesuaiAturan = true;
            }
            cek(gagalSesuaiAturan, "Pilihan aksi " + invalidChoice + " harus ditolak");
        }
        lulus("TC-03 Pilihan aksi tidak valid (0 dan 9) ditolak IllegalArgumentException");

        // TC-04: Enkapsulasi takeDamage (damage berlebih -> HP 0, damage -1 ditolak)
        monster.takeDamage(999);
        cek(monster.getHp() == 0, "HP tidak boleh kurang dari 0");
        cek(!monster.isAlive(), "Monster dengan HP 0 harus berstatus tidak hidup");
        cek(svc.isBattleOver(hero, monster), "Pertarungan harus berakhir saat HP monster 0");

        boolean tolakDamageNegatif = false;
        try {
            hero.takeDamage(-1);
        } catch (IllegalArgumentException e) {
            tolakDamageNegatif = true;
        }
        cek(tolakDamageNegatif, "takeDamage(-1) harus ditolak");
        lulus("TC-04 Enkapsulasi takeDamage (batas HP >= 0 dan tolak damage -1)");

        // TC-05: Nilai batas panjang nama Character (kosong ditolak, 24 diterima, 25 ditolak)
        boolean tolakNamaKosong = false;
        try {
            new Warrior("   ");
        } catch (IllegalArgumentException e) {
            tolakNamaKosong = true;
        }
        cek(tolakNamaKosong, "Nama kosong/blank harus ditolak");

        Character batas24 = new Warrior("A".repeat(Character.MAX_NAME_LENGTH));
        cek(batas24.getName().length() == 24, "Nama tepat 24 karakter harus diterima");

        boolean tolak25 = false;
        try {
            new Warrior("A".repeat(Character.MAX_NAME_LENGTH + 1));
        } catch (IllegalArgumentException e) {
            tolak25 = true;
        }
        cek(tolak25, "Nama 25 karakter harus ditolak");
        lulus("TC-05 Nilai batas panjang nama Character (blank ditolak, 24 valid, 25 ditolak)");

        // TC-06: Polimorfisme Mage (Fireball) & KNF-04 (skill baru tanpa ubah BattleService)
        var mage = new Mage("Flora");
        var targetMonster = new Monster("Orc", Difficulty.NORMAL);
        int fireballDmg = svc.executePlayerAction(mage, targetMonster, 2);
        cek(fireballDmg == 50, "Fireball Mage harus memberi 50 damage");
        cek(targetMonster.getHp() == 60, "HP Orc harus tersisa 60");

        Skill thunderBoltSkill = new Skill() {
            @Override
            public String getName() {
                return "Thunder Bolt";
            }

            @Override
            public int use(Character user, Character target) {
                int customDmg = user.getAttack() + 15;
                target.takeDamage(customDmg);
                return customDmg;
            }
        };
        Character customHero = new Character("Paladin Uji", 120, 25, thunderBoltSkill) {
            @Override
            public String getRole() {
                return "Paladin";
            }
        };
        int customSkillDmg = svc.executePlayerAction(customHero, targetMonster, 2);
        cek(customSkillDmg == 40, "Skill baru Thunder Bolt harus berjalan polimorfik");
        lulus("TC-06 Polimorfisme Mage (Fireball) & KNF-04 (skill baru Thunder Bolt)");

        // TC-07: Giliran monster otomatis (executeEnemyTurn) & resetBattleStats
        Random fixedRng = new Random(0L) {
            @Override
            public double nextDouble() {
                return 0.10; // < 0.20 -> memicu MonsterSmash (round(16*1.5)+6 = 30)
            }
        };
        var enemySvc = new BattleService(silentDisplay, fixedRng);
        var heroTarget = new Warrior("Budi");
        var activeMonster = new Monster("Troll", Difficulty.NORMAL);
        int enemyDmg = enemySvc.executeEnemyTurn(activeMonster, heroTarget);
        cek(enemyDmg == 30, "Peluang < 0.20 harus memicu MonsterSmash (30 dmg)");
        cek(heroTarget.getHp() == 110, "HP Budi harus tersisa 110");
        enemySvc.resetBattleStats();
        cek(enemySvc.getTurns() == 0 && enemySvc.getTotalPlayerDamage() == 0, "resetBattleStats harus mereset ke 0");
        lulus("TC-07 Giliran monster (MonsterSmash 20%) & resetBattleStats");

        System.out.println("Semua uji BattleService lulus (" + passedCount + "/" + passedCount + ").");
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
