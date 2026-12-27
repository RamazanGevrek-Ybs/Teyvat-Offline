package emu.grasscutter.game.gcg;

import com.google.gson.JsonObject;

/** One running card game, see {@link GcgRules#start}. */
public record GcgMatch(int id) {
    /** Answers the open request of this side; {@code null} lets the server make this one move. */
    public void answer(int side, JsonObject response) {
        GcgRules.call("answer", id, side, String.valueOf(response));
    }

    /** Lets the server play this side from now on, or gives it back to the player. */
    public void setAuto(int side, boolean on) {
        GcgRules.call("setAuto", id, side, on);
    }

    public void giveUp(int side) {
        GcgRules.call("giveUp", id, side);
    }
}
