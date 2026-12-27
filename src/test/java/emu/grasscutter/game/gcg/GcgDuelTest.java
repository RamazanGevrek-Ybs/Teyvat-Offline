package emu.grasscutter.game.gcg;

import static org.junit.jupiter.api.Assertions.*;

import com.google.protobuf.MessageLite;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GCGDuelMessages.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.LockSupport;
import org.junit.jupiter.api.Test;

/** Plays duels with a client that only knows the messages. */
final class GcgDuelTest {
    private static final class Client implements GcgDuel.Client {
        final BlockingQueue<Map.Entry<Integer, MessageLite>> sent = new LinkedBlockingQueue<>();
        final CompletableFuture<Integer> winner = new CompletableFuture<>();
        volatile GCGEndReason reason;

        @Override
        public void send(int opcode, MessageLite message) {
            this.sent.add(Map.entry(opcode, message));
        }

        @Override
        public void onEnd(int winner, GCGEndReason reason) {
            this.reason = reason;
            this.winner.complete(winner);
        }

        @Override
        public void onFailed(String error) {
            this.winner.completeExceptionally(new AssertionError(error));
        }

        <T extends MessageLite> T next(int opcode, Class<T> type) throws Exception {
            while (true) {
                var entry = this.sent.poll(30, TimeUnit.SECONDS);
                assertNotNull(entry, "message " + opcode + " never came");
                if (entry.getKey() == opcode) return type.cast(entry.getValue());
            }
        }
    }

    private final Client client = new Client();
    private final GcgDuel duel =
            new GcgDuel(
                    30111, GCGGameBusinessType.GCG_GAME_BUSINESS_TYPE_QUEST, List.of(), this.client);

    /** Autoplay with a clock that is far ahead, so nobody has to wait for the client's pictures. */
    private void playByItself() {
        this.duel.setAuto(true);
        var clock =
                new Thread(
                        () -> {
                            while (!this.duel.isEnded()) {
                                this.duel.onTick(System.currentTimeMillis() + 86_400_000);
                                LockSupport.parkNanos(1_000_000);
                            }
                        });
        clock.setDaemon(true);
        clock.start();
    }

    /** The client shows every move, so the server waits for it as a person would. */
    @Test
    void autoplayWaitsForThePictures() throws Exception {
        this.start(3).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        this.duel.setAuto(true);
        this.duel.ready();
        this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        while (this.client.sent.poll(500, TimeUnit.MILLISECONDS) != null) {}
        this.duel.onTick(System.currentTimeMillis());
        Thread.sleep(500);
        assertTrue(
                this.client.sent.stream()
                        .noneMatch(entry -> entry.getKey() == PacketOpcodes.GCGMessagePackNotify),
                "the client is still busy");
        this.duel.onTick(System.currentTimeMillis() + 60_000);
        this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        assertFalse(this.duel.isEnded(), "one move at a time");
    }

    private CompletableFuture<GcgMatch> start(int seed) {
        return this.duel.start(
                GcgTableTest.DECKS[0], GcgTableTest.DECKS[1], seed, GcgRules.Skill.HARD, GcgRules.Mode.DUEL);
    }

    private static GCGOperationReq pass(int number) {
        return GCGOperationReq.newBuilder()
                .setOpSeq(number)
                .setOp(GCGOperation.newBuilder().setOpPass(GCGOperationPass.getDefaultInstance()))
                .build();
    }

    @Test
    void nothingHappensBeforeTheClientIsReady() throws Exception {
        this.duel.ask();
        this.start(3).get(60, TimeUnit.SECONDS);
        var table = this.client.next(PacketOpcodes.GCGAskDuelRsp, GCGAskDuelRsp.class).getDuel();
        assertEquals(30111, table.getGameId());
        assertEquals(1, table.getControllerId());
        assertTrue(Set.of(1, 2).contains(table.getCurControllerId()));
        assertEquals(2, table.getFieldListCount());
        assertEquals(3, table.getFieldList(0).getCharacterZone().getCardListCount());
        assertEquals(0, table.getFieldList(0).getHandZone().getCardListCount());
        assertEquals(30, table.getFieldList(0).getDeckCardNum());
        this.playByItself();
        assertNull(this.client.sent.poll(1, TimeUnit.SECONDS));

        this.duel.ready();
        this.client.next(PacketOpcodes.GCGInitFinishRsp, GCGInitFinishRsp.class);
        int number = table.getServerSeq();
        while (true) {
            var pack =
                    this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
            assertEquals(++number, pack.getServerSeq());
            var last = pack.getMsgPackList(pack.getMsgPackListCount() - 1);
            if (last.getActionType() == GCGActionType.GCG_ACTION_TYPE_GAME_OVER) break;
        }
        assertTrue(Set.of(1, 2).contains(this.client.winner.get(1, TimeUnit.SECONDS)));
        assertTrue(this.duel.isEnded());
    }

    @Test
    void wrongMovesAreRefusedAndGivingUpLoses() throws Exception {
        this.start(4).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        this.duel.ready();
        // The first question is which cards to swap, so ending the round does not fit.
        this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        Thread.sleep(200);
        this.duel.operate(pass(7));
        var answer = this.client.next(PacketOpcodes.GCGOperationRsp, GCGOperationRsp.class);
        assertEquals(7, answer.getOpSeq());
        assertNotEquals(0, answer.getRetcode());

        var surrender =
                GCGOperationReq.newBuilder()
                        .setOpSeq(8)
                        .setOp(
                                GCGOperation.newBuilder()
                                        .setOpSurrender(GCGOperationSurrender.getDefaultInstance()))
                        .build();
        this.duel.operate(surrender);
        answer = this.client.next(PacketOpcodes.GCGOperationRsp, GCGOperationRsp.class);
        assertEquals(0, answer.getRetcode());
        assertEquals(2, this.client.winner.get(30, TimeUnit.SECONDS));
        assertEquals(GCGEndReason.GCG_END_REASON_SURRENDER, this.client.reason);
        this.duel.operate(pass(9));
        answer = this.client.next(PacketOpcodes.GCGOperationRsp, GCGOperationRsp.class);
        assertEquals(GcgDuel.NOT_RUNNING, answer.getRetcode());
    }

    @Test
    void theTableCanBeOpenedAgain() throws Exception {
        this.start(5).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        this.duel.ready();
        this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        Thread.sleep(200);
        this.client.sent.clear();
        this.duel.ask();
        var table = this.client.next(PacketOpcodes.GCGAskDuelRsp, GCGAskDuelRsp.class).getDuel();
        assertEquals(5, table.getFieldList(0).getHandZone().getCardListCount());
        assertTrue(table.getServerSeq() > 0);
        this.duel.ready();
        this.duel.giveUp();
        assertEquals(2, this.client.winner.get(30, TimeUnit.SECONDS));
    }

    /** The first lesson: no cards to swap, the dice of its texts, and an opponent that announces. */
    @Test
    void theFirstLessonFollowsItsScript() throws Exception {
        var own = new GcgRules.Deck(List.of(1301, 1103), List.of(), true);
        var other = new GcgRules.Deck(List.of(3001, 3302), List.of(), true);
        var dice =
                List.of(
                        List.of("PYRO", "PYRO", "PYRO", "PYRO", "OMNI", "OMNI", "CRYO", "HYDRO"),
                        List.of("PYRO", "HYDRO", "ELECTRO", "ELECTRO", "GEO", "GEO", "GEO", "DENDRO"));
        var mode = GcgLessons.mode(new GcgLessons.Lesson(30101, true, 0, dice), true);
        this.duel.start(own, other, 6, GcgRules.Skill.EASY, mode).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        this.playByItself();
        this.duel.ready();
        assertTrue(Set.of(1, 2).contains(this.client.winner.get(30, TimeUnit.SECONDS)));

        var messages =
                this.client.sent.stream()
                        .filter(entry -> entry.getKey() == PacketOpcodes.GCGMessagePackNotify)
                        .flatMap(entry -> ((GCGMessagePackNotify) entry.getValue()).getMsgPackListList().stream())
                        .flatMap(pack -> pack.getMsgListList().stream())
                        .toList();
        assertTrue(
                messages.stream()
                        .noneMatch(
                                m ->
                                        m.getPhaseChange().getAfterPhase()
                                                == GCGPhaseType.GCG_PHASE_TYPE_REDRAW));
        var choices =
                messages.stream()
                        .map(GCGMessage::getPhaseChange)
                        .filter(change -> change.getAfterPhase() == GCGPhaseType.GCG_PHASE_TYPE_ON_STAGE)
                        .map(
                                change ->
                                        change.getAllowControllerListList().stream()
                                                .map(pair -> pair.getValue())
                                                .toList())
                        .toList();
        assertEquals(
                List.of(List.of(1, 1)),
                choices,
                "both sides choose their first character in the same phase");
        var rolls = messages.stream().filter(GCGMessage::hasDiceRoll).map(GCGMessage::getDiceRoll).toList();
        assertTrue(rolls.stream().allMatch(roll -> roll.getControllerId() == 1), "the opponent has no dice");
        assertEquals(
                List.of(1, 2, 3, 3, 3, 3, 8, 8),
                rolls.get(0).getDiceSideListValueList().stream().sorted().toList());
        var plan = messages.stream().filter(GCGMessage::hasPveIntentionInfo).findFirst().orElseThrow();
        assertEquals(2, plan.getPveIntentionInfo().getIntentionMapCount());
        assertTrue(messages.stream().anyMatch(GCGMessage::hasPveIntentionChange));
    }

    /** In some lessons a character already stands in front, and the teacher does not mention it. */
    @Test
    void aLessonCanNameTheFirstCharacter() throws Exception {
        var own = new GcgRules.Deck(List.of(1301, 1103), List.of(), true);
        var other = new GcgRules.Deck(List.of(3302), List.of(), true);
        var dice =
                List.of(
                        List.of("CRYO", "PYRO", "ELECTRO", "ELECTRO", "GEO", "GEO", "DENDRO", "DENDRO"));
        var mode = GcgLessons.mode(new GcgLessons.Lesson(30102, true, 1103, dice), true);
        this.duel.start(own, other, 6, GcgRules.Skill.EASY, mode).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        var fields =
                this.client
                        .next(PacketOpcodes.GCGAskDuelRsp, GCGAskDuelRsp.class)
                        .getDuel()
                        .getFieldListList();
        assertEquals(2, fields.get(0).getOnStageCharacterGuid(), "Kaeya is the second card");
        assertEquals(3, fields.get(1).getOnStageCharacterGuid());
        this.duel.ready();
        var messages = new ArrayList<GCGMessage>();
        while (messages.stream()
                .noneMatch(m -> m.getPhaseChange().getAfterPhase() == GCGPhaseType.GCG_PHASE_TYPE_REROLL)) {
            this.client
                    .next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class)
                    .getMsgPackListList()
                    .forEach(pack -> messages.addAll(pack.getMsgListList()));
        }
        assertTrue(messages.stream().noneMatch(GCGMessage::hasSelectOnStage));
        // The teacher points at a skill as soon as the turn begins: its costs are known by then.
        this.operateWhenAsked(
                GCGOperationReq.newBuilder()
                        .setOpSeq(1)
                        .setOp(GCGOperation.newBuilder().setOpReroll(GCGOperationReroll.newBuilder()))
                        .build());
        boolean costs = false;
        boolean turn = false;
        var phases = new ArrayList<GCGPhaseType>();
        while (!turn) {
            for (var pack :
                    this.client
                            .next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class)
                            .getMsgPackListList()) {
                for (var message : pack.getMsgListList()) {
                    costs |= message.hasCostRevise();
                    if (message.hasPhaseChange()) phases.add(message.getPhaseChange().getAfterPhase());
                    turn |= message.getPhaseChange().getAfterPhase() == GCGPhaseType.GCG_PHASE_TYPE_MAIN;
                    if (turn && !costs) fail("the turn began before the costs were known");
                }
            }
        }
        // The buttons only appear when the client comes back into the turn.
        assertEquals(
                List.of(
                        GCGPhaseType.GCG_PHASE_TYPE_MAIN,
                        GCGPhaseType.GCG_PHASE_TYPE_MAIN,
                        GCGPhaseType.GCG_PHASE_TYPE_DIE,
                        GCGPhaseType.GCG_PHASE_TYPE_MAIN),
                phases.subList(phases.size() - 4, phases.size()));
        var stage =
                messages.stream()
                        .map(GCGMessage::getPhaseChange)
                        .filter(m -> m.getAfterPhase() == GCGPhaseType.GCG_PHASE_TYPE_ON_STAGE)
                        .toList();
        assertEquals(1, stage.size());
        assertTrue(
                stage.get(0).getAllowControllerListList().stream().allMatch(pair -> pair.getValue() == 0));
    }

    private static final List<String> EIGHT =
            List.of("HYDRO", "HYDRO", "HYDRO", "HYDRO", "HYDRO", "HYDRO", "HYDRO", "HYDRO");

    /** The costs that are known when the player's turn begins or goes on after a quick action. */
    private GCGCostReviseInfo untilContinued(boolean goesOn) throws Exception {
        GCGCostReviseInfo costs = null;
        while (true) {
            for (var pack :
                    this.client
                            .next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class)
                            .getMsgPackListList()) {
                for (var message : pack.getMsgListList()) {
                    if (message.hasCostRevise()) costs = message.getCostRevise().getCostRevise();
                    boolean now =
                            goesOn
                                    ? message.hasPhaseContinue()
                                    : message.getPhaseChange().getAfterPhase()
                                            == GCGPhaseType.GCG_PHASE_TYPE_MAIN;
                    if (!now) continue;
                    assertNotNull(costs, "the costs come first");
                    return costs;
                }
            }
        }
    }

    /** The phase is told a moment before the player is asked; nobody moves that fast but a test. */
    private void operateWhenAsked(GCGOperationReq request) throws Exception {
        for (int i = 0; i < 500; i++) {
            this.duel.operate(request);
            var answer =
                    this.client.sent.stream()
                            .filter(entry -> entry.getKey() == PacketOpcodes.GCGOperationRsp)
                            .reduce((first, second) -> second)
                            .orElseThrow();
            if (((GCGOperationRsp) answer.getValue()).getRetcode() == 0) return;
            this.client.sent.remove(answer);
            Thread.sleep(10);
        }
        fail("the move was never allowed");
    }

    /** The teacher speaks about the hand when the client shows it, which takes all cards at once. */
    @Test
    void aLessonDealsTheHandAtOnce() throws Exception {
        var own =
                new GcgRules.Deck(
                        List.of(1301, 1103),
                        List.of(332001, 311401, 311301, 311201, 311101, 321006, 333005),
                        true);
        var other = new GcgRules.Deck(List.of(3304), List.of(), true);
        var mode = GcgLessons.mode(new GcgLessons.Lesson(30104, true, 1301, List.of(EIGHT, EIGHT)), true);
        this.duel.start(own, other, 6, GcgRules.Skill.EASY, mode).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        this.duel.ready();
        var moves = new ArrayList<GCGMsgMoveCard>();
        var phases = new ArrayList<GCGPhaseType>();
        while (!phases.contains(GCGPhaseType.GCG_PHASE_TYPE_REROLL)) {
            for (var pack :
                    this.client
                            .next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class)
                            .getMsgPackListList()) {
                for (var message : pack.getMsgListList()) {
                    if (message.hasPhaseChange()) phases.add(message.getPhaseChange().getAfterPhase());
                    if (message.hasMoveCard()) moves.add(message.getMoveCard());
                }
            }
        }
        assertEquals(1, moves.size());
        assertEquals(List.of(3, 4, 5, 6, 7), moves.get(0).getCardGuidListList());
        // The claymore goes to Diluc, and the player goes on.
        this.operateWhenAsked(
                GCGOperationReq.newBuilder()
                        .setOpSeq(1)
                        .setOp(GCGOperation.newBuilder().setOpReroll(GCGOperationReroll.newBuilder()))
                        .build());
        var costs = this.untilContinued(false);
        assertTrue(costs.getCanUseHandCardIdListList().contains(311301), "named by its kind");
        this.operateWhenAsked(
                GCGOperationReq.newBuilder()
                        .setOpSeq(2)
                        .setOp(
                                GCGOperation.newBuilder()
                                        .setOpPlayCard(
                                                GCGOperationPlayCard.newBuilder()
                                                        .setCardGuid(5)
                                                        .addTargetCardGuidList(1)
                                                        .addCostDiceIndexList(0)
                                                        .addCostDiceIndexList(1)))
                        .build());
        costs = this.untilContinued(true);
        assertFalse(costs.getCanUseHandCardIdListList().contains(311301));
        assertFalse(phases.contains(GCGPhaseType.GCG_PHASE_TYPE_REDRAW), "nothing to swap here");
        assertEquals(6, GCGMsgMoveCard.FROM_FIELD_NUMBER);
        assertEquals(15, GCGMsgMoveCard.TO_FIELD_NUMBER);
    }

    /** Starsigns is for the active character: the client names it, the rules know no target. */
    @Test
    void aCardWithoutAChoiceMayNameItsCharacter() throws Exception {
        var own =
                new GcgRules.Deck(
                        List.of(1301, 1103),
                        List.of(332008, 311401, 311301, 311201, 311101, 321006, 333005),
                        true);
        var other = new GcgRules.Deck(List.of(3304), List.of(), true);
        var mode = GcgLessons.mode(new GcgLessons.Lesson(30104, true, 1301, List.of(EIGHT, EIGHT)), true);
        this.duel.start(own, other, 6, GcgRules.Skill.EASY, mode).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        this.duel.ready();
        this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        while (this.client.sent.stream()
                .noneMatch(entry -> entry.getValue().toString().contains("GCG_PHASE_TYPE_REROLL"))) {
            Thread.sleep(10);
        }
        this.operateWhenAsked(
                GCGOperationReq.newBuilder()
                        .setOpSeq(1)
                        .setOp(GCGOperation.newBuilder().setOpReroll(GCGOperationReroll.newBuilder()))
                        .build());
        this.untilContinued(false);
        this.operateWhenAsked(
                GCGOperationReq.newBuilder()
                        .setOpSeq(2)
                        .setOp(
                                GCGOperation.newBuilder()
                                        .setOpPlayCard(
                                                GCGOperationPlayCard.newBuilder()
                                                        .setCardGuid(3)
                                                        .addTargetCardGuidList(1)
                                                        .addCostDiceIndexList(0)
                                                        .addCostDiceIndexList(1)))
                        .build());
        this.untilContinued(true);
    }

    /** The order in which the client of the game opens a table. */
    @Test
    void theStartEndsWhenTheClientIsPrepared() throws Exception {
        this.start(9).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        var table = this.client.next(PacketOpcodes.GCGAskDuelRsp, GCGAskDuelRsp.class).getDuel();
        assertEquals(GCGPhaseType.GCG_PHASE_TYPE_START, table.getPhase().getPhaseType());
        assertEquals(Map.of(1, 1, 2, 1), table.getPhase().getAllowControllerMapMap());
        assertTrue(this.client.sent.isEmpty());

        this.duel.prepare(1000);
        this.client.next(PacketOpcodes.GCGDuelPrepareRsp, GCGDuelPrepareRsp.class);
        var pack = this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        var seated = pack.getMsgPackList(0).getMsgList(0).getUpdateController();
        assertEquals(2, seated.getAllowControllerListCount());
        assertTrue(seated.getAllowControllerListList().stream().allMatch(pair -> pair.getValue() == 0));
        this.duel.prepare(6000);
        this.client.next(PacketOpcodes.GCGDuelPrepareRsp, GCGDuelPrepareRsp.class);
        assertTrue(this.client.sent.isEmpty(), "the start ends only once");

        this.duel.ask();
        var again = this.client.next(PacketOpcodes.GCGAskDuelRsp, GCGAskDuelRsp.class).getDuel();
        assertEquals(Map.of(1, 0, 2, 0), again.getPhase().getAllowControllerMapMap());
        assertEquals(pack.getServerSeq(), again.getServerSeq());
        this.duel.ready();
        var next = this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        assertEquals(pack.getServerSeq() + 1, next.getServerSeq());
        var change = next.getMsgPackList(0).getMsgList(0).getPhaseChange();
        assertEquals(GCGPhaseType.GCG_PHASE_TYPE_START, change.getBeforePhase());
        assertEquals(GCGPhaseType.GCG_PHASE_TYPE_DRAW, change.getAfterPhase());
    }

    /** A client that never answers gets the cards anyway, and then its way out. */
    @Test
    void aLostClientLeavesTheTable() throws Exception {
        this.start(8).get(60, TimeUnit.SECONDS);
        this.duel.ask();
        this.client.next(PacketOpcodes.GCGAskDuelRsp, GCGAskDuelRsp.class);
        this.duel.prepare(1000);
        this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        this.duel.onTick(1500);
        assertTrue(this.client.sent.isEmpty());
        this.duel.onTick(12_000);
        this.client.next(PacketOpcodes.GCGMessagePackNotify, GCGMessagePackNotify.class);
        assertFalse(this.client.winner.isDone());
        this.duel.prepare(27_000);
        assertThrows(ExecutionException.class, () -> this.client.winner.get(5, TimeUnit.SECONDS));
    }

    @Test
    void unknownCardsAreReportedAtTheStart() {
        var strange = new GcgRules.Deck(List.of(99999), List.of(), true);
        var started =
                this.duel.start(GcgTableTest.DECKS[0], strange, 1, GcgRules.Skill.EASY, GcgRules.Mode.DUEL);
        assertThrows(ExecutionException.class, () -> started.get(60, TimeUnit.SECONDS));
    }
}
