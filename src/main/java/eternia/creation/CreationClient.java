package eternia.creation;

/** Client-side entry for creation messages (kept separate so the server never loads screen classes). */
public final class CreationClient {
    private CreationClient() {}
    public static void receive(CreationOpen o) { WhiteRoomScreen.receive(o); }
}
