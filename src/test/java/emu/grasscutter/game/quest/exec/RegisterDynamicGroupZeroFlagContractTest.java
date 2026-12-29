package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** The native restored action includes an optional literal zero, not another group ID. */
class RegisterDynamicGroupZeroFlagContractTest {
    @Test
    void preservesOneArgumentGrammar() {
        assertArrayEquals(
                new int[] {133212145}, ExecRegisterDynamicGroupOnly.parseGroupIds("133212145"));
        assertArrayEquals(
                new int[] {133212145, 133212146},
                ExecRegisterDynamicGroupOnly.parseGroupIds(" 133212145, 133212146,133212145 "));
    }

    @Test
    void acceptsRestoredZeroFlag() {
        assertArrayEquals(
                new int[] {133212145},
                ExecRegisterDynamicGroupOnly.parseGroupIds("133212145", "0"));
        assertArrayEquals(
                new int[] {133212145, 133212146},
                ExecRegisterDynamicGroupOnly.parseGroupIds("133212145,133212146,133212145", "0"));
    }

    @Test
    void rejectsUnsupportedFlagsAndArities() {
        for (String flag : new String[] {null, "", "1", "-1", "00", " 0 ", "x", "133212146"}) {
            assertArrayEquals(
                    new int[0], ExecRegisterDynamicGroupOnly.parseGroupIds("133212145", flag));
        }
        assertArrayEquals(new int[0], ExecRegisterDynamicGroupOnly.parseGroupIds());
        assertArrayEquals(new int[0], ExecRegisterDynamicGroupOnly.parseGroupIds((String[]) null));
        assertArrayEquals(
                new int[0], ExecRegisterDynamicGroupOnly.parseGroupIds("133212145", "0", "0"));
    }

    @Test
    void malformedGroupListFailsAsAWhole() {
        for (String ids : new String[] {
            null, "", " ", "0", "-1", "abc", "2147483648",
            "133212145,", ",133212145", "133212145,,133212146",
            "133212145,0", "133212145,abc"
        }) {
            assertArrayEquals(new int[0], ExecRegisterDynamicGroupOnly.parseGroupIds(ids));
            assertArrayEquals(new int[0], ExecRegisterDynamicGroupOnly.parseGroupIds(ids, "0"));
        }
    }
}
