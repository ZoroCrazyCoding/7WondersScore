package com.example.sevenwondersscore;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.InternalHelpers;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.snapshot.EmptyNode;
import com.google.firebase.database.snapshot.IndexedNode;
import com.google.firebase.database.snapshot.NodeUtilities;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;

import static com.example.sevenwondersscore.GameArchive.CLASSIC;
import static com.example.sevenwondersscore.GameArchive.DUEL;
import static com.example.sevenwondersscore.GameTransfer.Choice.*;
import static org.junit.Assert.*;

public class GameTransferTest {
    private final MutableData remote = InternalHelpers.createMutableData(EmptyNode.Empty());
    private final GameArchive local = new GameArchive();

    private GameResult game(String mode, String id) {
        GameResult game = new GameResult(id, 789L, mode, "Ada", "points", 2);
        game.players.add(new GameResult.PlayerResult("Ada", 8, Arrays.asList(3, 5)));
        game.players.add(new GameResult.PlayerResult("Sasha", 6, Arrays.asList(2, 4)));
        return game;
    }

    private GameTransfer snapshot() {
        DataSnapshot data = InternalHelpers.createDataSnapshot(null,
                IndexedNode.from(NodeUtilities.NodeFromJSON(remote.getValue())));
        return new GameTransfer(local, data);
    }

    @Test
    public void emptyDatabaseGetsBothModesAndFullPantheonScores() {
        GameResult duel = game(DUEL, "duel");
        duel.expansions.add("Pantheon");
        duel.players.get(0).grandTemples = 3;
        duel.players.get(0).divinities = 5;
        local.games(CLASSIC).put("classic", game(CLASSIC, "classic"));
        local.games(DUEL).put("duel", duel);
        Gson gson = new Gson();
        GameArchive reopened = gson.fromJson(gson.toJson(local), GameArchive.class);
        assertTrue(reopened.valid());
        assertTrue(new GameTransfer(reopened, null).update(remote, IF_EMPTY));
        assertTrue(remote.hasChild(CLASSIC + "/classic"));
        GameResult uploaded = remote.child(DUEL + "/duel").getValue(GameResult.class);
        assertEquals(gson.toJsonTree(duel), gson.toJsonTree(uploaded));
    }

    @Test
    public void automaticTransferAbortsIfSomeoneSavedInTheOtherMode() {
        local.games(CLASSIC).put("a", game(CLASSIC, "a"));
        GameTransfer transfer = snapshot();
        remote.child(DUEL + "/b").setValue(game(DUEL, "b"));
        Object before = remote.getValue();
        assertFalse(transfer.update(remote, IF_EMPTY));
        assertEquals(before, remote.getValue());
        assertEquals(1, local.size());
    }

    @Test
    public void mergeIsRepeatableAndRetainsCollidingGamesAndUnknownFields() {
        GameResult other = game(DUEL, "a");
        other.timestamp++;
        remote.child(DUEL + "/a").setValue(other);
        remote.child(CLASSIC + "/old/extra").setValue("preserve");
        local.games(DUEL).put("a", game(DUEL, "a"));
        GameTransfer transfer = snapshot();
        assertTrue(transfer.update(remote, MERGE));
        assertTrue(transfer.update(remote, MERGE));
        assertEquals(2, remote.child(DUEL).getChildrenCount());
        assertEquals(790L, remote.child(DUEL + "/a/timestamp").getValue());
        assertEquals(789L, remote.child(DUEL + "/a-local/timestamp").getValue());
        assertEquals("a-local", remote.child(DUEL + "/a-local/gameId").getValue());
        assertEquals("preserve", remote.child(CLASSIC + "/old/extra").getValue());
        assertEquals("a", local.games(DUEL).get("a").gameId);
    }

    @Test
    public void replaceClearsOnlyTheTwoGameModesAndRequiresUnchangedData() {
        remote.child("unrelated").setValue(42L);
        remote.child(CLASSIC + "/old").setValue(game(CLASSIC, "old"));
        local.games(DUEL).put("new", game(DUEL, "new"));
        GameTransfer previous = snapshot();
        remote.child(DUEL + "/later").setValue(game(DUEL, "later"));
        assertFalse(previous.update(remote, REPLACE));
        assertTrue(remote.hasChild(DUEL + "/later"));
        assertTrue(snapshot().update(remote, REPLACE));
        assertFalse(remote.hasChild(CLASSIC));
        assertFalse(remote.hasChild(DUEL + "/later"));
        assertTrue(remote.hasChild(DUEL + "/new"));
        assertEquals(42L, remote.child("unrelated").getValue());
    }

    @Test
    public void keepOnlineNeverWritesAndCleanupPreservesLaterOfflineGames() {
        remote.child(DUEL + "/saved").setValue(game(DUEL, "saved"));
        local.games(CLASSIC).put("a", game(CLASSIC, "a"));
        Object before = remote.getValue();
        assertFalse(snapshot().update(remote, KEEP_ONLINE));
        assertEquals(before, remote.getValue());
        GameArchive current = new GameArchive();
        current.games(CLASSIC).putAll(local.games(CLASSIC));
        current.games(CLASSIC).put("b", game(CLASSIC, "b"));
        current.remove(local);
        assertEquals(1, current.size());
        assertTrue(current.games(CLASSIC).containsKey("b"));
    }
}
