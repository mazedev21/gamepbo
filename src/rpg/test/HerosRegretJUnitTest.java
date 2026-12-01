package rpg.test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import rpg.exception.BattleStateException;
import rpg.exception.InvalidActionException;
import rpg.model.Character;
import rpg.model.Difficulty;
import rpg.model.Mage;
import rpg.model.Monster;
import rpg.model.TurnRecord;
import rpg.model.Warrior;
import rpg.repository.InMemoryRepository;
import rpg.repository.Repository;
import rpg.service.BattleService;
import rpg.service.GameSettings;
import rpg.service.SettingsService;
import rpg.ui.BattleDisplay;

/**
 * Rangkaian uji otomatis JUnit 5 (Pengujian v4) mencakup uji unit
 * (partisi & nilai batas) dan uji integrasi antarmodul.
 */
class HerosRegretJUnitTest {

    private List<String> capturedMessages;
    private boolean lastWinnerFlag;
    private int lastSummaryTurns;
    private int lastSummaryDamage;
    private BattleDisplay mockDisplay;
    private BattleService battleService;
    private SettingsService settingsService;

    @BeforeEach
    void setUp() {
        capturedMessages = new ArrayList<>();
        lastWinnerFlag = false;
        lastSummaryTurns = 0;
        lastSummaryDamage = 0;

        mockDisplay = new BattleDisplay() {
            @Override
            public void showMessage(String message) {
                capturedMessages.add(message);
            }

            @Override
            public void showHpBar(Character character) {}

            @Override
            public void showSummary(int turns, int totalDamage, boolean playerWon) {
                lastSummaryTurns = turns;
                lastSummaryDamage = totalDamage;
                lastWinnerFlag = playerWon;
            }
        };

        battleService = new BattleService(mockDisplay, new Random(42L));
        settingsService = new SettingsService(new GameSettings());
    }

    // =========================================================================
    // UJI UNIT: ENKAPSULASI & NILAI BATAS CHARACTER
    // =========================================================================

    @ParameterizedTest(name = "takeDamage({0}) dari HP 140 -> sisa {1}")
    @CsvSource({"1, 139", "140, 0", "999, 0"})
    @DisplayName("Uji batas takeDamage pada Warrior (valid, tepat 0, dan berlebih)")
    void testTakeDamageBoundary(int dmg, int expectedHp) {
        Warrior w = new Warrior("Arthur");
        w.takeDamage(dmg);
        assertEquals(expectedHp, w.getHp());
    }

    @Test
    @DisplayName("takeDamage(-1) ditolak dengan IllegalArgumentException")
    void testTakeDamageNegativeRejected() {
        Warrior w = new Warrior("Arthur");
        assertThrows(IllegalArgumentException.class, () -> w.takeDamage(-1));
    }

    @Test
    @DisplayName("Nilai batas panjang nama Character: blank ditolak, 24 diterima, 25 ditolak")
    void testCharacterNameLengthBoundary() {
        assertAll(
            () -> assertThrows(IllegalArgumentException.class, () -> new Warrior("   ")),
            () -> assertEquals(24, new Warrior("A".repeat(24)).getName().length()),
            () -> assertThrows(IllegalArgumentException.class, () -> new Warrior("A".repeat(25)))
        );
    }

    // =========================================================================
    // UJI UNIT: EXCEPTION KHUSUS & PARTISI AKSI BATTLESERVICE
    // =========================================================================

    @Test
    @DisplayName("Pilihan aksi 1 (Serangan Biasa) dan 2 (Power Strike) menghasilkan damage sesuai")
    void testPlayerValidActions() throws Exception {
        Warrior hero = new Warrior("Andi");
        Monster goblin = new Monster("Goblin", Difficulty.NORMAL);

        int dmg1 = battleService.executePlayerAction(hero, goblin, 1);
        int dmg2 = battleService.executePlayerAction(hero, goblin, 2);

        assertAll(
            () -> assertEquals(20, dmg1),
            () -> assertEquals(40, dmg2),
            () -> assertEquals(50, goblin.getHp()),
            () -> assertEquals(2, battleService.getTurns()),
            () -> assertEquals(60, battleService.getTotalPlayerDamage())
        );
    }

    @ParameterizedTest(name = "Pilihan aksi {0} ditolak dengan InvalidActionException")
    @CsvSource({"0", "3", "9", "-1"})
    @DisplayName("Pilihan aksi di luar 1/2 melempar InvalidActionException")
    void testPlayerInvalidActionThrowsException(int invalidChoice) {
        Warrior hero = new Warrior("Andi");
        Monster goblin = new Monster("Goblin", Difficulty.NORMAL);

        InvalidActionException ex = assertThrows(
            InvalidActionException.class,
            () -> battleService.executePlayerAction(hero, goblin, invalidChoice)
        );
        assertEquals(invalidChoice, ex.getInvalidChoice());
    }

    @Test
    @DisplayName("Menyerang monster yang sudah tumbang (0 HP) melempar BattleStateException")
    void testAttackDefeatedEnemyThrowsBattleStateException() {
        Warrior hero = new Warrior("Andi");
        Monster goblin = new Monster("Goblin", Difficulty.NORMAL);
        goblin.takeDamage(999);

        BattleStateException ex = assertThrows(
            BattleStateException.class,
            () -> battleService.executePlayerAction(hero, goblin, 1)
        );
        assertAll(
            () -> assertEquals("Goblin", ex.getCharacterName()),
            () -> assertEquals(0, ex.getCurrentHp())
        );
    }

    // =========================================================================
    // UJI UNIT: COLLECTION, EQUALS/HASHCODE, & REPOSITORY GENERIK
    // =========================================================================

    @Test
    @DisplayName("Dua TurnRecord dengan sequenceId sama dianggap satu di HashSet (equals/hashCode)")
    void testTurnRecordEqualsAndHashCode() {
        Set<TurnRecord> set = new HashSet<>();
        set.add(new TurnRecord(1, 1, "Andi", "Goblin", "Power Strike", 40, 70));
        set.add(new TurnRecord(1, 1, "Andi", "Goblin", "Power Strike", 40, 70));

        assertEquals(1, set.size());
    }

    @Test
    @DisplayName("InMemoryRepository<TurnRecord, Integer> menyimpan, mencari via Optional, dan menghitung entitas")
    void testGenericRepositoryCrud() {
        Repository<TurnRecord, Integer> repo = new InMemoryRepository<>(TurnRecord::getSequenceId);
        TurnRecord rec = new TurnRecord(1, 1, "Andi", "Goblin", "Power Strike", 40, 70);
        repo.save(rec);

        assertAll(
            () -> assertEquals(1, repo.count()),
            () -> assertTrue(repo.findById(1).isPresent()),
            () -> assertFalse(repo.findById(99).isPresent()),
            () -> assertEquals(1, repo.findAll().size())
        );
    }

    // =========================================================================
    // UJI UNIT: SETTINGS SERVICE & DIFFICULTY
    // =========================================================================

    @Test
    @DisplayName("Pengaturan tingkat kesulitan mengubah statistik Monster dan dapat di-reset ke NORMAL")
    void testSettingsDifficultyAndReset() {
        assertEquals(Difficulty.NORMAL, settingsService.getCurrentDifficulty());

        settingsService.changeDifficulty(Difficulty.MUDAH);
        Monster easy = new Monster("Goblin", settingsService.getCurrentDifficulty());
        assertEquals(88, easy.getMaxHp());

        settingsService.changeDifficulty(Difficulty.SULIT);
        Monster hard = new Monster("Goblin", settingsService.getCurrentDifficulty());
        assertEquals(143, hard.getMaxHp());

        settingsService.resetDifficulty();
        assertEquals(Difficulty.NORMAL, settingsService.getCurrentDifficulty());
    }

    @Test
    @DisplayName("changeDifficulty(null) ditolak dengan IllegalArgumentException")
    void testSettingsNullRejected() {
        assertThrows(IllegalArgumentException.class, () -> settingsService.changeDifficulty(null));
    }

    // =========================================================================
    // UJI INTEGRASI (>= 2 KASUS UJI INTEGRASI ANTARMODUL)
    // =========================================================================

    @Test
    @DisplayName("Uji Integrasi 1: Sesi pertarungan Mage vs Monster SULIT hingga menang dan ringkasan tercatat")
    void testIntegrationMageVictoryFlow() throws Exception {
        settingsService.changeDifficulty(Difficulty.SULIT);
        Mage mage = new Mage("Flora");
        Monster monster = new Monster("Orc", settingsService.getCurrentDifficulty()); // 143 HP

        while (!battleService.isBattleOver(mage, monster)) {
            battleService.executePlayerAction(mage, monster, 2); // Fireball 50 dmg
            if (!battleService.isBattleOver(mage, monster)) {
                battleService.executeEnemyTurn(monster, mage);
            }
        }
        battleService.concludeBattle(mage, monster);

        Map<String, Integer> damageSummary = battleService.getDamageSummaryByActor();
        assertAll(
            () -> assertTrue(lastWinnerFlag, "Mage harus menang dalam 3 giliran Fireball (150 >= 143)"),
            () -> assertEquals(3, lastSummaryTurns),
            () -> assertEquals(150, lastSummaryDamage),
            () -> assertTrue(battleService.getUsedSkills().contains("Fireball")),
            () -> assertEquals(150, damageSummary.get("Flora")),
            () -> assertFalse(capturedMessages.isEmpty())
        );
    }

    @Test
    @DisplayName("Uji Integrasi 2: Reset statistik pertarungan membersihkan repository dan counter untuk sesi baru")
    void testIntegrationResetBattleSession() throws Exception {
        Warrior warrior = new Warrior("Henji");
        Monster monster = new Monster("Goblin", Difficulty.NORMAL);

        battleService.executePlayerAction(warrior, monster, 2);
        assertEquals(1, battleService.getTurnHistory().size());

        battleService.resetBattleStats();
        assertAll(
            () -> assertEquals(0, battleService.getTurns()),
            () -> assertEquals(0, battleService.getTotalPlayerDamage()),
            () -> assertTrue(battleService.getTurnHistory().isEmpty()),
            () -> assertTrue(battleService.getUsedSkills().isEmpty())
        );
    }

    @Test
    @DisplayName("Uji Integrasi 3: Monster.createRandomMonster berintegrasi dengan SettingsService menghasilkan statistik valid")
    void testIntegrationRandomMonsterWithSettings() {
        settingsService.changeDifficulty(Difficulty.MUDAH);
        Monster m = Monster.createRandomMonster(settingsService.getCurrentDifficulty(), new Random(123L));

        assertAll(
            () -> assertTrue(m.getMaxHp() >= 80 && m.getMaxHp() <= 100),
            () -> assertTrue(m.getAttack() >= 11 && m.getAttack() <= 15),
            () -> assertEquals("Monster", m.getRole())
        );
    }
}
