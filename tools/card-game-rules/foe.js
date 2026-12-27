// The opponent of an adventure. It has no dice and no cards: before every round it announces the
// skills it is going to use, and then uses them one after the other.

/** No data says how many skills an opponent announces, so this number is our own. */
const SKILLS_PER_ROUND = 2;

export function createFoe(game) {
  game.players[1].config.alwaysOmni = true;
  const intentions = new Map();

  const skills = (id) => {
    const list = game.state.data.characters.get(id)?.skills ?? [];
    const of = (type) => list.filter((skill) => skill.skillType === type).map((skill) => skill.id);
    return { normal: of("normal"), elemental: of("elemental"), burst: of("burst") };
  };

  return {
    /** Decides what every character is going to do; returns [[character, [skills]]]. */
    plan(player) {
      intentions.clear();
      for (const character of player.character) {
        if (character.defeated) continue;
        const { normal, elemental, burst } = skills(character.definitionId);
        let energy = character.energy;
        const list = [];
        for (let i = 0; i < SKILLS_PER_ROUND; i++) {
          const full = character.maxEnergy > 0 && energy >= character.maxEnergy && burst.length;
          const from = full ? burst : i === 0 && elemental.length || !normal.length ? elemental : normal;
          if (!from.length) break;
          energy = full ? 0 : energy + 1;
          list.push(from[Math.floor(Math.random() * from.length)]);
        }
        intentions.set(character.id, list);
      }
      return [...intentions];
    },

    /** The next announced skill or the end of the round; null if the bot should decide. */
    play(request, state) {
      if (request.$case === "chooseActive") {
        // One after the other, in the order of the deck.
        return { move: { response: { $case: "chooseActive",
          value: { activeCharacterId: request.value.candidateIds[0] } } } };
      }
      if (request.$case !== "action") return null;
      const actions = request.value.action;
      const move = (index) => ({ response: { $case: "action",
        value: { chosenActionIndex: index, usedDice: actions[index].autoSelectedDice } } });
      const active = state.player[1].activeCharacterId;
      const list = intentions.get(active) ?? [];
      while (list.length) {
        const skill = list.shift();
        const index = actions.findIndex((a) => !a.validity && a.action.$case === "useSkill"
            && a.action.value.skillDefinitionId === skill);
        if (index >= 0) return { move: move(index), used: [active, skill] };
      }
      return { move: move(actions.findIndex((a) => a.action.$case === "declareEnd")) };
    },
  };
}
