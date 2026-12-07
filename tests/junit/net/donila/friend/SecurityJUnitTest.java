package net.donila.friend;

import net.donila.friend.mind.SecurityRegression;
import org.junit.jupiter.api.Test;

final class SecurityJUnitTest {
    @Test void legacyMigrationAndAccess() { SecurityRegression.main(new String[0]); }
}
