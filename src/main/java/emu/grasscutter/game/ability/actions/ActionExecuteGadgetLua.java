package emu.grasscutter.game.ability.actions;

import com.google.protobuf.ByteString;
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
        if (action.predicates != null && !action.predicates.isEmpty()) {
            @SuppressWarnings("unchecked")
            var predicates = (List<Map<String, Object>>) (List<?>) action.predicates;
            if (!PredicateEvaluator.all(predicates, ability, ability.getOwner(), target, action)) {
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
                    || !(owner instanceof EntityClientGadget source)) return false;
            var scene = source.getScene();
            if (scene == null || scene.getEntities().get(source.getId()) != source) return false;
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
            } else return false;
            if (!(recipient instanceof EntityGadget gadget)
                    || gadget.getGadgetId() != expected || gadget.getScene() != scene
                    || scene.getEntities().get(gadget.getId()) != gadget
                    || gadget.getEntityController() == null) return false;
            return gadget.getEntityController().onClientExecuteRequest(gadget, 201, 0, 0) == 0;
        }

        // Preserve existing behavior for all unrelated callbacks.
        if (owner.getEntityController() != null) {
            var param1 = action.param1.getInt(ability);
            var param2 = action.param2.getInt(ability);
            var param3 = action.param3.getInt(ability);

            owner.getEntityController().onClientExecuteRequest(owner, param1, param2, param3);
            return true;
        }

        return false;
    }
}