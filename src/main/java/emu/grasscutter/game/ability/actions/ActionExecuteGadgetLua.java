package emu.grasscutter.game.ability.actions;

import com.google.protobuf.ByteString;
import emu.grasscutter.utils.QaRockSeedTrace;
import emu.grasscutter.data.binout.AbilityModifier.AbilityModifierAction;
import emu.grasscutter.game.ability.Ability;
import emu.grasscutter.game.ability.AbilityManager;
import emu.grasscutter.game.ability.PredicateEvaluator;
import emu.grasscutter.game.entity.EntityClientGadget;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.GameEntity;
import java.util.List;
import java.util.Map;

@AbilityAction(AbilityModifierAction.Type.ExecuteGadgetLua)
public class ActionExecuteGadgetLua extends AbilityActionHandler {
    private static final String ROCK_SEED = "SceneObj_Gear_ElemForce_RockSeed";
    private static final String ROCK_ABSORB = "SceneObj_Gear_ElemForce_Rock_AbsorbBullet";

    @Override
    public boolean execute(
            Ability ability,
            AbilityModifierAction action,
            ByteString abilityData,
            GameEntity target) {
        QaRockSeedTrace.action(ability, target, 20,
                "Owner".equals(action.target) ? 1 : "Target".equals(action.target) ? 2 : 0,
                AbilityManager.isServerOwnedChain() ? 1 : 0, 0);
        if (action.predicates != null && !action.predicates.isEmpty()) {
            @SuppressWarnings("unchecked")
            var predicates = (List<Map<String, Object>>) (List<?>) action.predicates;
            if (!PredicateEvaluator.all(predicates, ability, ability.getOwner(), target, action)) {
                QaRockSeedTrace.action(ability, target, 21, 0, 0, 0);
                return true;
            }
        }
        GameEntity owner = ability.getOwner();
        String name = ability.getData() == null ? null : ability.getData().abilityName;
        if (ROCK_SEED.equals(name) || ROCK_ABSORB.equals(name)) {
            // Authored client callbacks, not a server-generated state transition. Resolve the
            // explicit linked controller or reported recipient, without a fallback to self.
            if (AbilityManager.isServerOwnedChain() || action.otherTargets != null
                    || action.param1.getInt(ability) != 201
                    || action.param2.getInt(ability) != 0
                    || action.param3.getInt(ability) != 0
                    || !(owner instanceof EntityClientGadget source)) {
                QaRockSeedTrace.action(ability, target, 27, 1, 0, 0);
                return false;
            }
            var scene = source.getScene();
            if (scene == null || scene.getEntities().get(source.getId()) != source) {
                QaRockSeedTrace.action(ability, target, 27, 2, 0, 0);
                return false;
            }
            GameEntity recipient;
            int expected;
            if (ROCK_SEED.equals(name) && source.getGadgetId() == 70330022
                    && "Owner".equals(action.target)) {
                recipient = scene.getEntities().get(source.getOwnerEntityId());
                expected = 70330021;
            } else if (ROCK_ABSORB.equals(name) && source.getGadgetId() == 70330020
                    && "Target".equals(action.target)) {
                recipient = target;
                expected = 70330019;
            } else {
                QaRockSeedTrace.action(ability, target, 27, 3, 0, 0);
                return false;
            }
            if (!(recipient instanceof EntityGadget gadget)
                    || gadget.getGadgetId() != expected || gadget.getScene() != scene
                    || scene.getEntities().get(gadget.getId()) != gadget
                    || gadget.getEntityController() == null) {
                QaRockSeedTrace.action(ability, recipient, 27, 4, 0, 0);
                return false;
            }
            QaRockSeedTrace.action(ability, gadget, 25, 201, 0, 0);
            var result = gadget.getEntityController().onClientExecuteRequest(gadget, 201, 0, 0);
            QaRockSeedTrace.action(ability, gadget, 26, result, 0, 0);
            return result == 0;
        }

        // Preserve existing behavior for all unrelated callbacks.
        if (owner.getEntityController() != null) {
            var param1 = action.param1.getInt(ability);
            var param2 = action.param2.getInt(ability);
            var param3 = action.param3.getInt(ability);

            QaRockSeedTrace.action(ability, target, 22, param1, param2, param3);
            var result = owner.getEntityController().onClientExecuteRequest(owner, param1, param2, param3);
            QaRockSeedTrace.action(ability, target, 23, result, 0, 0);
            return true;
        }

        QaRockSeedTrace.action(ability, target, 24, 0, 0, 0);
        return false;
    }
}