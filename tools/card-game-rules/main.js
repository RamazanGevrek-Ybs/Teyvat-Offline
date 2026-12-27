// The side of the card game that runs in the server's script engine. GcgRules.java calls it.
import "./polyfills.js";
import "core-js/actual/symbol/dispose";
import "core-js/actual/symbol/async-dispose";
import "fast-text-encoding";
import "./opponents.js";
import getData from "@gi-tcg/data";
import { CURRENT_VERSION, Game, setAsyncContext } from "@gi-tcg/core";
import { bot, SKILL, WEIGHTS } from "./bot.js";
import { createFoe } from "./foe.js";

setAsyncContext(false);

const games = new Map();
let events = [];

globalThis.gcg = {
  version: () => CURRENT_VERSION,

  /** Everything that happened since the last call, as JSON: a list of [game, what, side, data]. */
  take() {
    const all = "[" + events.join(",") + "]";
    events = [];
    return all;
  },

  /**
   * Starts a game.
   *
   * @param id the server's number for it
   * @param decks JSON: two of {characters: [3 ids], cards: [30 ids], noShuffle}
   * @param watched JSON: the sides players sit on; the bot plays the others
   * @param skill "easy", "normal" or "hard"
   * @param mode JSON: {adventure, fixedHand, dice}, see GcgRules.Mode
   */
  start(id, decks, seed, watched, skill, mode) {
    const sides = JSON.parse(watched);
    const { adventure = false, dice = [], ...rest } = JSON.parse(mode ?? "{}");
    // Without cards there is nothing to swap either.
    const fixedHand = rest.fixedHand || !JSON.parse(decks)[0].cards.length;
    const game = new Game(Game.createInitialState({
      data: getData(), decks: JSON.parse(decks), randomSeed: seed,
    }));
    if (dice.length) {
      // A lesson talks about certain dice, so the player has to throw them.
      const throws = [...dice];
      const mutator = game.mutator;
      const random = mutator.randomDice.bind(mutator);
      mutator.randomDice = (count, omni) => {
        const next = !omni && count > 0 ? throws.shift() : undefined;
        return next ? [...next.slice(0, count), ...random(Math.max(0, count - next.length))] : random(count, omni);
      };
    }
    const foe = adventure ? createFoe(game) : null;
    const tell = (what, who, data) => events.push(JSON.stringify([id, what, who, data]));
    const failed = (error) => { games.delete(id); tell("failed", -1, String(error?.stack ?? error)); };
    const states = [null, null];
    const entry = { game, auto: [!sides.includes(0), !sides.includes(1)], waiting: [null, null], started: [false, false] };
    const play = (who, request) => {
      // Who lets the server play does not want its mistakes.
      if (who !== 1) return bot(WEIGHTS, who, request, states[who], 0);
      if (!foe) return bot(WEIGHTS, who, request, states[who], SKILL[skill] ?? 0);
      const answer = foe.play(request, states[who]);
      if (answer) return answer.used ? (tell("intentionDone", 0, answer.used), answer.move) : answer.move;
      return bot(WEIGHTS, who, request, states[who], 0);
    };
    // What the client of an adventure does not know: swapped cards and the dice of the opponent.
    const hidden = ({ $case, value: m }) => $case === "handleEvent"
        || fixedHand && $case === "playerStatusChange" && m.status === 2
        || foe && m?.who === 1 && ($case === "resetDice" || $case === "playerStatusChange" && m.status === 3);
    for (const who of [0, 1]) {
      const io = game.players[who].io;
      io.notify = (data) => {
        states[who] = data.state;
        if (!sides.includes(who)) return;
        // Most notifications only say that a rule was looked at. The table itself is big: it goes
        // along at the start and with every request.
        const mutation = data.mutation.filter((m) => !hidden(m.mutation ?? m));
        if (foe && mutation.some((m) => (m = m.mutation ?? m).$case === "changePhase" && m.value.newPhase === 3 && m.value.hasChange)) {
          tell("intention", who, foe.plan(data.state.player[1]));
        }
        const first = !entry.started[who];
        entry.started[who] = true;
        if (first) tell("notify", who, { mutation, state: data.state });
        else if (mutation.length) tell("notify", who, { mutation });
      };
      io.rpc = async ({ request }) => {
        if (request.$case === "switchHands" && fixedHand) {
          return { response: { $case: "switchHands", value: { removedHandIds: [] } } };
        }
        if (entry.auto[who]) return play(who, request);
        const answer = await new Promise((resolve) => {
          entry.waiting[who] = resolve;
          tell("request", who, { ...request, state: states[who] });
        });
        // null: the bot makes this one move
        return answer === null ? play(who, request) : answer;
      };
    }
    game.onIoError = failed;
    games.set(id, entry);
    game.start().then((winner) => { games.delete(id); tell("end", winner ?? -1, null); }, failed);
  },

  /** Answers the open request of a side; "null" lets the bot make the move. */
  answer(id, who, json) {
    const entry = games.get(id);
    const resolve = entry?.waiting[who];
    if (!resolve) return false;
    entry.waiting[who] = null;
    resolve(JSON.parse(json));
    return true;
  },

  setAuto(id, who, on) {
    const entry = games.get(id);
    if (!entry) return;
    entry.auto[who] = on;
    if (on) gcg.answer(id, who, "null");
  },

  giveUp(id, who) {
    games.get(id)?.game.giveUp(who);
  },
};
