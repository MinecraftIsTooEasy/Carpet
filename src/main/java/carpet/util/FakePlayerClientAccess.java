package carpet.util;

/** Marks the client entity after the server identifies a Carpet fake player. */
public interface FakePlayerClientAccess {

    boolean carpet$isFakePlayer();

    void carpet$markFakePlayer();
}
