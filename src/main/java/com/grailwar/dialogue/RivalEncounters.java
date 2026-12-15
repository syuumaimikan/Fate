package com.grailwar.dialogue;

import com.grailwar.core.ServantType;

import javax.annotation.Nullable;

import static com.grailwar.core.ServantType.*;

/** Compact list of the matchups that have an exchange on entering combat. */
public enum RivalEncounters {
    ENUMA(GILGAMESH, ENKIDU, true),
    FIFTH_WAR(EMIYA, CU_CHULAINN, true),
    RED_AND_BLACK(KARNA, SIEGFRIED, true),
    LIONHEART(ENKIDU, RICHARD, true),
    TREASURY(GILGAMESH, LANCELOT_BERSERKER, true),
    TEMPLE_GATE(KOJIRO, EMIYA, true),
    BLACK_SWORD(ARTORIA_ALTER, HERACLES, true),
    RIDER_CHARGE(ARTORIA_ALTER, MEDUSA, true),
    CEDAR(ENKIDU, HUMBABA, true),
    AMAZON(HIPPOLYTA, ALCIDES, true),
    ROUND_TABLE(ARTHUR, MORDRED, false),
    HOLLOW(ARAYA_SOUREN, SHIKI_RYOUGI, true),
    MANSION(AOKO, ALICE_KUONJI, false),
    TREASURY_AND_FORGE(GILGAMESH, EMIYA, true);

    private static final RivalEncounters[] MATCHUPS = values();
    private final ServantType first;
    private final ServantType second;
    private final boolean rogueDuel;

    RivalEncounters(ServantType first, ServantType second, boolean rogueDuel) {
        this.first = first;
        this.second = second;
        this.rogueDuel = rogueDuel;
    }

    @Nullable
    public static RivalEncounters between(ServantType a, ServantType b) {
        for (RivalEncounters pair : MATCHUPS) {
            if ((pair.first == a && pair.second == b) || (pair.first == b && pair.second == a)) return pair;
        }
        return null;
    }

    public static boolean duelAsRogues(ServantType a, ServantType b) {
        RivalEncounters exchange = between(a, b);
        return exchange != null && exchange.rogueDuel;
    }

    public String line(ServantType speaker) {
        return "grailwar.rival." + name().toLowerCase(java.util.Locale.ROOT) + (speaker == first ? ".first" : ".second");
    }
}
