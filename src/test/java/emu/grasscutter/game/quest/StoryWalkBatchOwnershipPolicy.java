package emu.grasscutter.game.quest;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Test-only exact synthetic ownership ledger, fail closed: at most two sequential scenarios. */
final class StoryWalkBatchOwnershipPolicy {
    static final int MAX_SCENARIOS = 2;

    record Inventory(Map<String, String> accounts, Map<Integer, String> players, int activePlayers) {
        Inventory {
            accounts = Map.copyOf(accounts);
            players = Map.copyOf(players);
        }
    }

    private final Map<String, String> accounts = new HashMap<>();
    private final Map<Integer, String> players = new HashMap<>();
    private final Set<String> completed = new HashSet<>();
    private String running;
    private boolean poisoned;

    void begin(String scenario, Inventory observed) {
        if (poisoned || running != null || completed.size() >= MAX_SCENARIOS
                || scenario == null || !scenario.matches("[a-z0-9_-]{1,48}")
                || completed.contains(scenario)) throw new IllegalStateException("invalid batch scenario boundary");
        requireMatch(observed, accounts, players);
        running = scenario;
    }

    void complete(String accountId, String username, int uid, Inventory observed) {
        if (poisoned || running == null || accountId == null || accountId.isBlank()
                || username == null || !username.matches("qabat[a-f0-9]{12}")
                || uid <= 0 || accounts.containsKey(accountId) || accounts.containsValue(username)
                || players.containsKey(uid)) throw new IllegalStateException("invalid new synthetic identity");
        var nextAccounts = new HashMap<>(accounts);
        var nextPlayers = new HashMap<>(players);
        nextAccounts.put(accountId, username);
        nextPlayers.put(uid, accountId);
        requireMatch(observed, nextAccounts, nextPlayers);
        accounts.put(accountId, username);
        players.put(uid, accountId);
        completed.add(running);
        running = null;
    }

    private static void requireMatch(Inventory observed, Map<String, String> expectedAccounts,
                                     Map<Integer, String> expectedPlayers) {
        if (observed == null || observed.activePlayers() != 0
                || !expectedAccounts.equals(observed.accounts())
                || !expectedPlayers.equals(observed.players())) {
            throw new IllegalStateException("batch ownership mismatch or active player");
        }
    }

    void poison() { poisoned = true; }

    int completedCount() { return completed.size(); }
}
