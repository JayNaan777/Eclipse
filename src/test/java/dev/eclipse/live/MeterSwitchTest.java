package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.MeterSwitch.Rule;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class MeterSwitchTest {
    private static Rule rule(String from, long at, String to) {
        return new Rule("revenant", from, at, to);
    }

    @Test
    void switchesAtTheRightTime() {
        Rule claim = rule("warden_heart", 66, "revenant_catalyst");
        Rule back = rule("revenant_catalyst", 0, "warden_heart");
        List<Rule> rules = List.of(back, claim);
        assertNull(MeterSwitch.next(rules, "warden_heart", 65));
        assertEquals(claim, MeterSwitch.next(rules, "warden_heart", 66));
        // It stays there until the meter starts over.
        assertNull(MeterSwitch.next(rules, "revenant_catalyst", 66));
        assertEquals(back, MeterSwitch.next(rules, "revenant_catalyst", 0));
        // Something you picked yourself is left alone, and so is what it does not know.
        assertNull(MeterSwitch.next(rules, "scythe_blade", 70));
        assertNull(MeterSwitch.next(rules, "", 70));
        assertEquals(66, MeterSwitch.next(List.of(rule("", 66, "revenant_catalyst")), "", 70).at());
        assertNull(MeterSwitch.next(List.of(), "warden_heart", 70));
    }

    @Test
    void neverTakesTurns() {
        Random random = new Random(1);
        for (int i = 0; i < 5000; i++) {
            List<Rule> rules = random.ints(6, 0, 100).mapToObj(n -> rule(List.of("", "a", "b", "c").get(random.nextInt(4)), n % 4, List.of("a", "b", "c").get(random.nextInt(3)))).toList();
            String on = "a";
            int switches = 0;
            for (Rule next; (next = MeterSwitch.next(rules, on, 3)) != null; on = next.to()) assertTrue(++switches <= 6, rules.toString());
        }
    }

    @Test
    void doesNotGoBackWhenTheSiteIsLate() {
        Map<String, Long> switched = new HashMap<>(Map.of("revenant", 66L));
        assertEquals(66, MeterSwitch.settled(switched, "revenant", 64));
        assertEquals(70, MeterSwitch.settled(switched, "revenant", 70));
        assertEquals(0, MeterSwitch.settled(switched, "revenant", 0));
        // It started over, so half full is only that.
        assertEquals(40, MeterSwitch.settled(switched, "revenant", 40));
    }

    @Test
    void readsWhatWasSaved() {
        Rule rule = rule("", 66, "revenant_catalyst");
        assertEquals(rule, Rule.parse(rule.line()));
        for (String broken : List.of("", "revenant||66|void_fang", "revenant|x|66|warden_heart", "nobody||66|warden_heart", "revenant||-1|warden_heart", "revenant||66")) assertNull(Rule.parse(broken), broken);
        assertTrue(RngTargets.ALL.stream().allMatch(activity -> activity.targets().stream().map(RngTargets.Target::id).distinct().count() == activity.targets().size()));
    }

    @Test
    void knowsWhatIsSelected() {
        for (String line : List.of("§aSELECTED", "Currently selected!", "§cClick to deselect")) assertTrue(MeterSwitch.isOn(line), line);
        for (String line : List.of("Click to select!", "Selected: Warden Heart", "Not selected")) assertTrue(!MeterSwitch.isOn(line), line);
    }
}
