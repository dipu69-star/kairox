const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_999";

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

async function seedCatalog() {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({ role: "admin" });
    await db.collection("anime").doc("anime_1").set({
      title: "Cyber Blade Zero",
      alternateTitle: "Saiba Buredo Zero",
      synopsis: "A futuristic samurai story.",
      posterUrl: "https://example.com/poster.jpg",
      bannerUrl: "https://example.com/banner.jpg",
      releaseYear: 2026,
      status: "ongoing",
      rating: 9.2,
      popularityScore: 980,
      episodeCount: 12,
      featured: true,
      trending: true,
      popular: true,
      published: true,
      genreIds: ["action"],
      genreNames: ["Action"],
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("anime").doc("anime_draft").set({
      title: "Draft Series",
      published: false,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("genres").doc("action").set({
      name: "Action",
      slug: "action",
      sortOrder: 1,
      active: true,
      createdAt: past,
    });
    await db.collection("seasons").doc("season_1").set({
      animeId: "anime_1",
      seasonNumber: 1,
      title: "Season 1",
      episodeCount: 12,
      published: true,
      createdAt: past,
    });
    await db.collection("episodes").doc("ep_1").set({
      animeId: "anime_1",
      seasonId: "season_1",
      animeTitle: "Cyber Blade Zero",
      seasonNumber: 1,
      episodeNumber: 1,
      title: "Neon Awakening",
      hlsUrl: "https://example.com/stream.m3u8",
      durationSeconds: 1440,
      published: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("videoAssets").doc("asset_1").set({
      episodeId: "ep_1",
      animeId: "anime_1",
      qualityLabel: "1080p",
      resolutionHeight: 1080,
      hlsUrl: "https://example.com/1080p.m3u8",
      status: "ready",
      createdAt: past,
    });
    await db.collection("subtitles").doc("sub_en").set({
      episodeId: "ep_1",
      languageCode: "en",
      label: "English",
      url: "https://example.com/en.vtt",
      active: true,
      createdAt: past,
    });
    await db.collection("appSettings").doc("public").set({
      maintenanceMode: false,
      featuredBannerTitle: "Featured This Season",
      minAndroidVersion: 1,
      updatedAt: past,
    });
  });
}

test("Unauthenticated users cannot read or write catalog or private data", async () => {
  await seedCatalog();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("anime").where("published", "==", true).get());
  await assertFails(unauthDb.collection("episodes").where("published", "==", true).get());
  await assertFails(unauthDb.collection("watchlists").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Signed-in user can query published catalog with aligned filters, cannot see drafts or write catalog", async () => {
  await seedCatalog();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Aligned filtered queries matching Kotlin repositories
  await assertSucceeds(aliceDb.collection("anime").where("published", "==", true).get());
  await assertSucceeds(aliceDb.collection("genres").where("active", "==", true).get());
  await assertSucceeds(
    aliceDb.collection("seasons").where("animeId", "==", "anime_1").where("published", "==", true).get()
  );
  await assertSucceeds(
    aliceDb.collection("episodes").where("animeId", "==", "anime_1").where("published", "==", true).get()
  );
  await assertSucceeds(
    aliceDb.collection("videoAssets").where("episodeId", "==", "ep_1").where("status", "==", "ready").get()
  );
  await assertSucceeds(
    aliceDb.collection("subtitles").where("episodeId", "==", "ep_1").where("active", "==", true).get()
  );
  await assertSucceeds(aliceDb.collection("appSettings").doc("public").get());

  // Draft anime & unfiltered queries must fail
  await assertFails(aliceDb.collection("anime").doc("anime_draft").get());
  await assertFails(aliceDb.collection("anime").get());
  await assertFails(aliceDb.collection("episodes").get());
  await assertFails(aliceDb.collection("appSettings").get());

  // Non-admin user cannot mutate catalog
  const now = new Date(Date.now() - 1000);
  await assertFails(
    aliceDb.collection("anime").doc("anime_hack").set({
      title: "Hacked",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin can publish new anime and episodes", async () => {
  await seedCatalog();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("anime").doc("anime_new").set({
      title: "Starlight Ronin",
      published: true,
      trending: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("episodes").doc("ep_new").set({
      animeId: "anime_new",
      episodeNumber: 1,
      title: "First Slash",
      hlsUrl: "https://example.com/ep_new.m3u8",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile enforces owner isolation, prevents role escalation & ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid create mirroring UserRepository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "user",
      preferredQuality: "Auto",
      preferredSubtitleLang: "en",
      autoPlayNext: true,
      themeMode: "dark",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Kai",
      preferredQuality: "1080p",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject role escalation, list PII scraping, or cross-user read
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Hacker",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Watch history enforces ownership, parent existence, and immutable fields", async () => {
  await seedCatalog();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const docId = `${ALICE_UID}_ep_1`;
  await assertSucceeds(
    aliceDb.collection("watchHistory").doc(docId).set({
      userId: ALICE_UID,
      animeId: "anime_1",
      episodeId: "ep_1",
      animeTitle: "Cyber Blade Zero",
      episodeTitle: "Neon Awakening",
      episodeNumber: 1,
      seasonNumber: 1,
      positionMs: 120000,
      durationMs: 1440000,
      progressPercent: 8,
      completed: false,
      lastWatchedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial progress sync update
  await assertSucceeds(
    aliceDb.collection("watchHistory").doc(docId).update({
      positionMs: 600000,
      progressPercent: 41,
      lastWatchedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Aligned list query succeeds, unfiltered fails
  await assertSucceeds(aliceDb.collection("watchHistory").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("watchHistory").get());

  // Cross-user access denied
  await assertFails(bobDb.collection("watchHistory").doc(docId).get());
  await assertFails(bobDb.collection("watchHistory").where("userId", "==", ALICE_UID).get());

  // Orphaned episode write denied
  await assertFails(
    aliceDb.collection("watchHistory").doc(`${ALICE_UID}_missing`).set({
      userId: ALICE_UID,
      animeId: "anime_1",
      episodeId: "missing_ep",
      positionMs: 0,
      durationMs: 1000,
      completed: false,
      lastWatchedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("watchHistory").doc(docId).update({
      positionMs: 700000,
      lastWatchedAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Watchlists and favorites enforce user isolation and reject @DocumentId field", async () => {
  await seedCatalog();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("watchlists").doc(`${ALICE_UID}_anime_1`).set({
      userId: ALICE_UID,
      animeId: "anime_1",
      animeTitle: "Cyber Blade Zero",
      status: "watching",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("favorites").doc(`${ALICE_UID}_anime_1`).set({
      userId: ALICE_UID,
      animeId: "anime_1",
      animeTitle: "Cyber Blade Zero",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("watchlists").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("favorites").where("userId", "==", ALICE_UID).get());

  // Reject ghost `id` field
  await assertFails(
    aliceDb.collection("favorites").doc(`${ALICE_UID}_ghost`).set({
      id: "ghost",
      userId: ALICE_UID,
      animeId: "anime_1",
      animeTitle: "Cyber Blade Zero",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user delete
  await assertFails(bobDb.collection("watchlists").doc(`${ALICE_UID}_anime_1`).delete());
  await assertFails(bobDb.collection("favorites").doc(`${ALICE_UID}_anime_1`).delete());
});
