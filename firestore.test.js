const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";
const CAROL = "carol_uid_003";
const ADMIN_EMAIL = "topupdz16@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 5000) {
  return new Date(Date.now() - ms);
}

function validAccount(uid) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    email: `${uid}@example.com`,
    ageVerified: true,
    birthYear: 1995,
    termsAccepted: true,
    privacyAccepted: true,
    notifyMessages: true,
    notifyMatches: true,
    notifyLikes: true,
    notifySecurity: true,
    readReceiptsEnabled: true,
    darkThemeEnabled: true,
    onboardingCompleted: true,
    accountStatus: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPublicProfile(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    displayName: "Alex Rivera",
    age: 28,
    gender: "MAN",
    lookingFor: "BOTH",
    bio: "Coffee, hiking, and late night jazz.",
    interests: ["Coffee", "Hiking", "Jazz"],
    intention: "DATING",
    languages: ["English", "Spanish"],
    city: "Austin",
    approxLat: 30.25,
    approxLng: -97.75,
    hasLocation: true,
    showDistance: true,
    showOnlineStatus: true,
    showAge: true,
    showCity: true,
    discoverable: true,
    photoUrls: [],
    verified: false,
    suspended: false,
    lastActiveAt: ts,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("publicProfiles").where("discoverable", "==", true).where("suspended", "==", false).get());
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("likes").doc(`${ALICE}_${BOB}`).get());
  await assertFails(db.collection("matches").where("memberUids", "array-contains", ALICE).get());
  await assertFails(db.collection("reports").get());
  await assertFails(db.collection("users").doc(ALICE).set(validAccount(ALICE)));
});

test("Private user account enforces PII isolation, age bounds, and status lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validAccount(ALICE)));
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").get());
  // Owner cannot self-suspend or modify accountStatus
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      accountStatus: "SUSPENDED",
      updatedAt: pastDate(1000),
    })
  );
  // Owner can update allowed preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      darkThemeEnabled: false,
      notifyLikes: false,
      updatedAt: pastDate(1000),
    })
  );
  // Reject under-18 birth year
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      birthYear: 2015,
      updatedAt: pastDate(500),
    })
  );
});

test("Public profiles enforce 18+, no self-verification, and aligned discover query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  // Reject minor age (< 18)
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE).set(validPublicProfile(ALICE, { age: 17 }))
  );
  // Reject self-assigned verified badge
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE).set(validPublicProfile(ALICE, { verified: true }))
  );
  // Reject extra @DocumentId id field
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE).set(validPublicProfile(ALICE, { id: ALICE }))
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE).set(
      validPublicProfile(ALICE, { createdAt: new Date(Date.now() + 60000) })
    )
  );
  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE).set(validPublicProfile(ALICE))
  );
  // Aligned discovery query succeeds
  await assertSucceeds(
    bobDb
      .collection("publicProfiles")
      .where("discoverable", "==", true)
      .where("suspended", "==", false)
      .get()
  );
  // Unfiltered list query fails
  await assertFails(bobDb.collection("publicProfiles").get());
  // Bob cannot modify Alice's profile
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE).update({
      bio: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
  // Alice cannot self-verify on update
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE).update({
      verified: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Likes, mutual matches, and chat messages enforce participant rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL).firestore();
  const ts = pastDate(8000);
  const matchId = `${ALICE}_${BOB}`; // ALICE < BOB lexicographically

  // Probing nonexistent like doc succeeds only for participants
  await assertSucceeds(aliceDb.collection("likes").doc(`${BOB}_${ALICE}`).get());
  await assertFails(carolDb.collection("likes").doc(`${BOB}_${ALICE}`).get());

  // Alice likes Bob
  await assertSucceeds(
    aliceDb.collection("likes").doc(`${ALICE}_${BOB}`).set({
      fromUid: ALICE,
      toUid: BOB,
      action: "LIKE",
      fromDisplayName: "Alice",
      fromAge: 26,
      fromCity: "Austin",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unilateral match by Alice fails because Bob hasn't liked Alice yet
  await assertFails(
    aliceDb.collection("matches").doc(matchId).set({
      memberUids: [ALICE, BOB],
      userAId: ALICE,
      userBId: BOB,
      status: "ACTIVE",
      lastMessageText: "",
      lastMessageSenderId: "",
      unreadCountA: 0,
      unreadCountB: 0,
      typingA: false,
      typingB: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob likes Alice back
  await assertSucceeds(
    bobDb.collection("likes").doc(`${BOB}_${ALICE}`).set({
      fromUid: BOB,
      toUid: ALICE,
      action: "LIKE",
      fromDisplayName: "Bob",
      fromAge: 28,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Now Bob creates the mutual match
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).set({
      memberUids: [ALICE, BOB],
      userAId: ALICE,
      userBId: BOB,
      status: "ACTIVE",
      lastMessageText: "",
      lastMessageSenderId: "",
      unreadCountA: 0,
      unreadCountB: 0,
      typingA: false,
      typingB: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Incoming likes query succeeds for Bob
  await assertSucceeds(
    bobDb.collection("likes").where("toUid", "==", BOB).where("action", "==", "LIKE").get()
  );

  // Match list aligned query succeeds for Alice, fails for Carol
  await assertSucceeds(aliceDb.collection("matches").where("memberUids", "array-contains", ALICE).get());
  await assertFails(carolDb.collection("matches").doc(matchId).get());

  // Alice sends message
  const msgRef = aliceDb.collection("matches").doc(matchId).collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      matchId,
      senderId: ALICE,
      memberUids: [ALICE, BOB],
      type: "TEXT",
      text: "Hey Bob!",
      deliveryStatus: "SENT",
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Carol cannot read Alice/Bob's message, list unfiltered, query Alice's messages, or send into their match
  await assertFails(
    carolDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    carolDb.collection("matches").doc(matchId).collection("messages").get()
  );
  await assertFails(
    carolDb
      .collection("matches")
      .doc(matchId)
      .collection("messages")
      .where("memberUids", "array-contains", ALICE)
      .get()
  );
  await assertFails(
    carolDb
      .collection("matches")
      .doc(matchId)
      .collection("messages")
      .doc("msg_carol")
      .set({
        matchId,
        senderId: CAROL,
        memberUids: [ALICE, BOB],
        type: "TEXT",
        text: "Intrusion",
        deliveryStatus: "SENT",
        deleted: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );
  // Bob can list messages & mark read
  await assertSucceeds(
    bobDb
      .collection("matches")
      .doc(matchId)
      .collection("messages")
      .where("memberUids", "array-contains", BOB)
      .get()
  );
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").update({
      deliveryStatus: "READ",
      updatedAt: pastDate(1000),
    })
  );
  // Alice can soft-delete her own message
  await assertSucceeds(
    msgRef.update({
      deleted: true,
      text: "",
      updatedAt: pastDate(500),
    })
  );
  // Unmatch is terminal
  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).update({
      status: "UNMATCHED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("matches").doc(matchId).update({
      status: "ACTIVE",
      updatedAt: pastDate(200),
    })
  );
});

test("Favorites and blocks stay strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("favorites").doc(BOB).set({
      targetUid: BOB,
      displayName: "Bob",
      age: 28,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("favorites").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("blocks").doc(CAROL).set({
      blockedUid: CAROL,
      reason: "Spam",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).collection("blocks").get());
});

test("Reports enforce verified admin email for moderation updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE,
      targetUid: BOB,
      targetType: "PROFILE",
      targetRefId: BOB,
      reason: "SPAM",
      details: "Suspicious link in bio.",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Reporter cannot update status
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "DISMISSED",
      updatedAt: pastDate(500),
    })
  );
  // Unverified spoofed admin email MUST fail
  await assertFails(spoofAdminDb.collection("reports").get());
  await assertFails(
    spoofAdminDb.collection("reports").doc("rep_1").update({
      status: "ACTION_TAKEN",
      updatedAt: pastDate(500),
    })
  );
  // Verified admin succeeds
  await assertSucceeds(realAdminDb.collection("reports").get());
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "ACTION_TAKEN",
      moderatorNote: "Reviewed and actioned.",
      updatedAt: pastDate(500),
    })
  );
});
