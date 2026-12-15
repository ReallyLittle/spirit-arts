package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.doll.DollRules.BodyPart;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DollSectionsTest {
    @Test void sectionsCoverTheDoll() {
        assertEquals(Optional.of(BodyPart.HEAD), DollSections.at(32, 10));
        assertEquals(Optional.of(BodyPart.ARM), DollSections.at(5, 30));
        assertEquals(Optional.of(BodyPart.ARM), DollSections.at(60, 30));
        assertEquals(Optional.of(BodyPart.TORSO), DollSections.at(32, 40));
        assertEquals(Optional.of(BodyPart.LEG), DollSections.at(26, 80));
        assertEquals(Optional.empty(), DollSections.at(1, 90));
        assertEquals(Optional.empty(), DollSections.at(-1, 10));
    }

    @Test void anySpotOnTheDollPicksTheNearestPart() {
        assertEquals(Optional.of(BodyPart.HEAD), DollSections.nearest(45, 5));
        assertEquals(Optional.of(BodyPart.ARM), DollSections.nearest(15, 45));
        assertEquals(Optional.of(BodyPart.LEG), DollSections.nearest(32, 70));
        assertEquals(Optional.of(BodyPart.TORSO), DollSections.nearest(32, 40));
        assertEquals(Optional.empty(), DollSections.nearest(60, 90)); // well off the doll
    }
}
