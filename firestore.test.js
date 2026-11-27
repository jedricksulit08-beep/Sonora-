const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "owner_jedrick_01";
const ADMIN_EMAIL = "jedrick.sulit08@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(unauthDb.collection("catalog_tracks").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("owner_updates").where("visibility", "==", "public").get());
  await assertFails(
    unauthDb.collection("catalog_tracks").doc("t1").set({
      title: "Unauth Track",
      artist: "Anon",
      album: "None",
      genre: "Lo-Fi",
      durationMs: 180000,
      audioUrl: "https://example.com/a.mp3",
      featured: false,
      visibility: "public",
      ownerUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("User profile, playlists, entries, liked tracks, and search history: owner CRUD succeeds, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // User profile create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Chill",
      updatedAt: updated,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Playlist create, update, entry create, and orphan entry rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_night").set({
      userId: ALICE_UID,
      name: "Midnight Rain",
      description: "Relaxing night beats",
      coverKey: "cover_midnight_lofi",
      trackCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_night").update({
      trackCount: 1,
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_night").collection("entries").doc("trk_1").set({
      userId: ALICE_UID,
      playlistId: "pl_night",
      trackId: "trk_1",
      title: "Velvet Rain",
      artist: "Sonora Collective",
      album: "Quiet Hours",
      genre: "Lo-Fi",
      durationMs: 185000,
      artworkUrl: "preset:midnight_lofi",
      audioUrl: "raw:sonora_midnight_rain",
      sourceType: "bundled",
      addedAt: updated,
    })
  );

  // Reject ghost field & extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_ghost").set({
      id: "pl_ghost",
      userId: ALICE_UID,
      name: "Ghost",
      coverKey: "cover_midnight_lofi",
      trackCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification on playlist
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_night").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Cross-user isolation on playlists & liked tracks
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_night").update({
      name: "Hijacked",
      updatedAt: updated,
    })
  );

  // Liked track create & delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("liked_tracks").doc("trk_1").set({
      userId: ALICE_UID,
      trackId: "trk_1",
      title: "Velvet Rain",
      artist: "Sonora Collective",
      album: "Quiet Hours",
      genre: "Lo-Fi",
      durationMs: 185000,
      audioUrl: "raw:sonora_midnight_rain",
      sourceType: "bundled",
      likedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("liked_tracks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("liked_tracks").get());

  // Search history create, list, delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("search_history").doc("sh_1").set({
      userId: ALICE_UID,
      query: "midnight lofi",
      searchedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("search_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("search_history").get());
});

test("Admin-only catalog_tracks and owner_updates: verified owner succeeds, regular & spoofed users denied", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedDb = testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const listenerDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Regular listener & unverified email spoof CANNOT write catalog_tracks or owner_updates
  await assertFails(
    listenerDb.collection("catalog_tracks").doc("cat_1").set({
      title: "Unauthorized Drop",
      artist: "Hacker",
      album: "None",
      genre: "Pop",
      durationMs: 200000,
      audioUrl: "https://example.com/song.mp3",
      featured: true,
      visibility: "public",
      ownerUid: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    spoofedDb.collection("owner_updates").doc("upd_spoof").set({
      title: "Spoofed Notice",
      message: "Fake update",
      versionTag: "v9.9",
      category: "notice",
      pinned: true,
      visibility: "public",
      ownerUid: "spoof_999",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Verified owner admin creates public & hidden tracks and owner updates
  await assertSucceeds(
    adminDb.collection("catalog_tracks").doc("cat_public").set({
      title: "Moonlight Harbor (Full)",
      artist: "Jedrick Studio",
      album: "Sonora Originals",
      genre: "Ambient",
      durationMs: 242000,
      artworkUrl: "https://example.com/cover.jpg",
      audioUrl: "https://example.com/full.mp3",
      lyrics: "Soft waves drift under silver skies...",
      featured: true,
      visibility: "public",
      ownerUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("catalog_tracks").doc("cat_hidden").set({
      title: "Draft Track",
      artist: "Jedrick Studio",
      album: "Vault",
      genre: "Chill",
      durationMs: 180000,
      audioUrl: "https://example.com/draft.mp3",
      featured: false,
      visibility: "hidden",
      ownerUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("owner_updates").doc("upd_1").set({
      title: "Sonora 1.0 Launch Drop",
      message: "Full-length offline mixes and relaxing dark studio UI are now live.",
      versionTag: "v1.0.0",
      category: "release",
      pinned: true,
      visibility: "public",
      ownerUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update by admin succeeds
  await assertSucceeds(
    adminDb.collection("owner_updates").doc("upd_1").update({
      title: "Sonora 1.0 Launch Drop (Updated)",
      pinned: false,
      updatedAt: updated,
    })
  );

  // Listener can list ONLY public catalog tracks and public owner updates
  await assertSucceeds(listenerDb.collection("catalog_tracks").where("visibility", "==", "public").get());
  await assertSucceeds(listenerDb.collection("owner_updates").where("visibility", "==", "public").get());
  // Unfiltered list or hidden doc read by listener fails
  await assertFails(listenerDb.collection("catalog_tracks").get());
  await assertFails(listenerDb.collection("catalog_tracks").doc("cat_hidden").get());
  await assertFails(listenerDb.collection("owner_updates").get());
  // Admin can list all
  await assertSucceeds(adminDb.collection("catalog_tracks").get());
  await assertSucceeds(adminDb.collection("owner_updates").get());

  // Reject future timestamp tamper
  await assertFails(
    adminDb.collection("owner_updates").doc("upd_future").set({
      title: "Future Update",
      message: "Tampered clock",
      versionTag: "v2.0",
      category: "release",
      pinned: false,
      visibility: "public",
      ownerUid: ADMIN_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
