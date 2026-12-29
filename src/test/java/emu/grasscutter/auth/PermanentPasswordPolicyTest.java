package emu.grasscutter.auth;
import static org.junit.jupiter.api.Assertions.*;
import at.favre.lib.crypto.bcrypt.BCrypt;
import emu.grasscutter.game.Account;
import org.junit.jupiter.api.Test;
final class PermanentPasswordPolicyTest {
    @Test void storedHashRequiredAndWrongPasswordDenied(){
        var a=new Account();
        assertFalse(DefaultAuthenticators.verifyPermanentPassword(a,"test-only-pass"));
        a.setPassword("legacy");assertFalse(DefaultAuthenticators.verifyPermanentPassword(a,"legacy"));
        a.setPassword("$2invalid");assertFalse(DefaultAuthenticators.verifyPermanentPassword(a,"test-only-pass"));
        a.setPassword(BCrypt.withDefaults().hashToString(6,"test-only-pass".toCharArray()));
        assertTrue(DefaultAuthenticators.verifyPermanentPassword(a,"test-only-pass"));
        assertFalse(DefaultAuthenticators.verifyPermanentPassword(a,"wrong"));
        assertFalse(DefaultAuthenticators.verifyPermanentPassword(a,null));
        assertFalse(DefaultAuthenticators.verifyPermanentPassword(a,""));
        assertFalse(DefaultAuthenticators.verifyPermanentPassword(null,"test-only-pass"));
    }
}
