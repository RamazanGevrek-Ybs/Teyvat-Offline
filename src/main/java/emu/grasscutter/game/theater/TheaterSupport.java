package emu.grasscutter.game.theater;

import dev.morphia.annotations.Entity;
import lombok.Getter;

/** A friend was helped by one of the own characters; saved with the owner of the character. */
@Entity
@Getter
public class TheaterSupport {
    int scheduleId;
    int uid;
    String nickname;
    int headImage;
    int avatarId;
    int costume;
    int difficultyId;
    int act;
    int stars;

    /** When the character was invited, in seconds. */
    int time;
}
