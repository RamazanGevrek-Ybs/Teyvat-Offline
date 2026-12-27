package emu.grasscutter.command.commands;

import emu.grasscutter.command.*;
import emu.grasscutter.game.gcg.GcgSystem;
import emu.grasscutter.game.player.Player;
import picocli.CommandLine;
import picocli.CommandLine.Parameters;

/** Lets the server play a player's side of the card game. */
@Command(
        label = "cards",
        permission = "",
        permissionTargeted = "player.cards.others",
        targetRequirement = Command.TargetRequirement.ONLINE)
public final class CardsCommand implements CommandHandler {
    private enum State {
        on,
        off
    }

    @Override
    public CommandLine createCommandLine(Player sender, Player targetPlayer) {
        return new CommandLine(new Args(sender, targetPlayer)).setCaseInsensitiveEnumValuesAllowed(true);
    }

    @CommandLine.Command(name = "cards")
    private static final class Args implements Runnable {
        private final Player sender;
        private final Player target;

        @Parameters(index = "0", paramLabel = "auto")
        private String what;

        @Parameters(index = "1", paramLabel = "<on|off>")
        private State state;

        private Args(Player sender, Player target) {
            this.sender = sender;
            this.target = target;
        }

        @Override
        public void run() {
            if (!"auto".equalsIgnoreCase(what)) {
                throw new CommandLine.ParameterException(
                        new CommandLine(this), "Expected: cards auto <on|off>");
            }
            boolean on = state == State.on;
            GcgSystem.setAuto(target, on);
            CommandOutput.sendMessage(
                    sender,
                    on
                            ? "Card game: the server plays your cards, also in the next games."
                            : "Card game: you play your cards yourself.");
        }
    }
}
