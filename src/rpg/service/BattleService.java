package rpg.service;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import rpg.exception.BattleStateException;
import rpg.exception.InvalidActionException;
import rpg.model.Character;
import rpg.model.TurnRecord;
import rpg.repository.InMemoryRepository;
import rpg.repository.Repository;
import rpg.ui.BattleDisplay;

/**
 * Kelas {@code BattleService} mengelola logika alur pertarungan bergiliran
 * satu lawan satu antara pahlawan pemain dan monster (KF-04 s.d. KF-10),
 * serta mencatat riwayat giliran ke dalam {@link Repository} generik (v4).
 */
public class BattleService {
    private static final double MONSTER_SKILL_CHANCE = 0.20; // KF-08: peluang 20% skill spesial

    private final BattleDisplay display;
    private final Random random;
    private final Repository<TurnRecord, Integer> turnRepository;
    private final Set<String> usedSkills = new HashSet<>();
    private int turns = 0;
    private int sequenceCounter = 0;
    private int totalPlayerDamage = 0;

    public BattleService(BattleDisplay display) {
        this(display, new Random(), new InMemoryRepository<>(TurnRecord::getSequenceId));
    }

    public BattleService(BattleDisplay display, Random random) {
        this(display, random, new InMemoryRepository<>(TurnRecord::getSequenceId));
    }

    public BattleService(
        BattleDisplay display,
        Random random,
        Repository<TurnRecord, Integer> turnRepository
    ) {
        if (display == null) {
            throw new IllegalArgumentException("Display wajib ada");
        }
        if (random == null) {
            throw new IllegalArgumentException("Random generator tidak boleh null");
        }
        if (turnRepository == null) {
            throw new IllegalArgumentException("Repository riwayat giliran tidak boleh null");
        }
        this.display = display;
        this.random = random;
        this.turnRepository = turnRepository;
    }

    /**
     * Mengeksekusi aksi pemain pada gilirannya (KF-05, KF-06, KF-07).
     *
     * @param player karakter pahlawan pemain
     * @param enemy  karakter monster lawan
     * @param choice pilihan aksi: {@code 1} untuk Serangan Biasa, {@code 2} untuk Skill Spesial
     * @return jumlah damage yang diberikan pemain kepada musuh
     * @throws InvalidActionException jika pilihan aksi di luar 1 atau 2
     * @throws BattleStateException   jika pemain atau musuh sudah tumbang
     */
    public int executePlayerAction(Character player, Character enemy, int choice)
        throws InvalidActionException, BattleStateException {
        validateActiveCombatants(player, enemy);
        if (choice != 1 && choice != 2) {
            throw new InvalidActionException(choice);
        }

        turns++;
        boolean useSpecial = (choice == 2);
        int dmg = executeSingleAttack(player, enemy, useSpecial, "Pemain");
        totalPlayerDamage += dmg;
        return dmg;
    }

    /**
     * Mengeksekusi giliran monster secara otomatis dengan peluang 20% memakai
     * skill spesial dan 80% memakai serangan biasa (KF-08).
     *
     * @param enemy  karakter monster
     * @param player karakter pahlawan pemain
     * @return jumlah damage yang diberikan monster kepada pemain
     * @throws BattleStateException jika monster atau pemain sudah tumbang
     */
    public int executeEnemyTurn(Character enemy, Character player) throws BattleStateException {
        validateActiveCombatants(player, enemy);
        boolean useSpecial = random.nextDouble() < MONSTER_SKILL_CHANCE;
        return executeSingleAttack(enemy, player, useSpecial, "Musuh");
    }

    /**
     * Helper hasil refactoring (Extract Method) untuk mengeksekusi serangan,
     * mencatat riwayat ke repository, memperbarui log dan bar HP secara konsisten.
     */
    private int executeSingleAttack(
        Character actor,
        Character target,
        boolean useSpecial,
        String actorTag
    ) {
        int dmg;
        String actionName;
        if (useSpecial) {
            dmg = actor.specialAttack(target);
            actionName = "Skill Spesial [" + actor.getSkillName() + "]";
            usedSkills.add(actor.getSkillName());
        } else {
            dmg = actor.basicAttack(target);
            actionName = "Serangan Biasa";
        }

        sequenceCounter++;
        turnRepository.save(new TurnRecord(
            sequenceCounter,
            turns,
            actor.getName(),
            target.getName(),
            actionName,
            dmg,
            target.getHp()
        ));

        display.showMessage(
            "[Giliran " + turns + " - " + actorTag + "] " + actor.getName() + " (" + actor.getRole() + ") "
            + "menggunakan " + actionName + " -> memberi " + dmg + " damage ke " + target.getName()
            + "! (HP " + target.getName() + ": " + target.getHp() + "/" + target.getMaxHp() + ")"
        );
        display.showHpBar(target);
        return dmg;
    }

    public boolean isBattleOver(Character player, Character enemy) {
        validateCombatants(player, enemy);
        return !player.isAlive() || !enemy.isAlive();
    }

    public void concludeBattle(Character player, Character enemy) {
        validateCombatants(player, enemy);
        boolean playerWon = player.isAlive() && !enemy.isAlive();
        display.showSummary(turns, totalPlayerDamage, playerWon);
    }

    public void resetBattleStats() {
        this.turns = 0;
        this.sequenceCounter = 0;
        this.totalPlayerDamage = 0;
        this.usedSkills.clear();
        this.turnRepository.clear();
    }

    private void validateCombatants(Character player, Character enemy) {
        if (player == null || enemy == null) {
            throw new IllegalArgumentException("Karakter pemain dan musuh tidak boleh null");
        }
    }

    private void validateActiveCombatants(Character player, Character enemy) throws BattleStateException {
        validateCombatants(player, enemy);
        if (!player.isAlive()) {
            throw new BattleStateException(
                "Aksi gagal: pahlawan " + player.getName() + " sudah tumbang",
                player.getName(),
                player.getHp()
            );
        }
        if (!enemy.isAlive()) {
            throw new BattleStateException(
                "Aksi gagal: monster " + enemy.getName() + " sudah tumbang",
                enemy.getName(),
                enemy.getHp()
            );
        }
    }

    public int getTurns() {
        return turns;
    }

    public int getTotalPlayerDamage() {
        return totalPlayerDamage;
    }

    public List<TurnRecord> getTurnHistory() {
        return turnRepository.findAll();
    }

    public Set<String> getUsedSkills() {
        return Collections.unmodifiableSet(usedSkills);
    }

    /**
     * Menghitung total damage yang dihasilkan masing-masing pelaku menggunakan Stream
     * dan {@link TreeMap} agar kunci nama pelaku terurut alfabetis.
     */
    public Map<String, Integer> getDamageSummaryByActor() {
        return turnRepository.findAll().stream()
            .collect(Collectors.groupingBy(
                TurnRecord::getActorName,
                TreeMap::new,
                Collectors.summingInt(TurnRecord::getDamage)
            ));
    }
}
