const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_123";
const FRIEND_UID = "friend_456";
const STRANGER_UID = "stranger_789";
const LEDGER_ID = "ledger_abc123";
const INVITE_CODE = "HISAB9";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

async function seedLedgerWithOwner() {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = pastTime(10000);
  const batch = ownerDb.batch();
  batch.set(ownerDb.collection("ledgers").doc(LEDGER_ID), {
    name: "Kalyan Friends",
    ownerId: OWNER_UID,
    inviteCode: INVITE_CODE,
    memberUids: [OWNER_UID],
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(ownerDb.collection("invites").doc(INVITE_CODE), {
    inviteCode: INVITE_CODE,
    ledgerId: LEDGER_ID,
    ledgerName: "Kalyan Friends",
    ownerId: OWNER_UID,
    active: true,
    createdAt: ts,
  });
  batch.set(
    ownerDb.collection("ledgers").doc(LEDGER_ID).collection("members").doc(OWNER_UID),
    {
      userId: OWNER_UID,
      displayName: "Owner Bhai",
      role: "owner",
      inviteCode: INVITE_CODE,
      joinedAt: ts,
    }
  );
  await assertSucceeds(batch.commit());
}

test("Unauthenticated users are denied all access", async () => {
  await seedLedgerWithOwner();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("ledgers").doc(LEDGER_ID).get());
  await assertFails(unauthDb.collection("invites").doc(INVITE_CODE).get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
});

test("User profiles are strictly owner-only", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const friendDb = testEnv.authenticatedContext(FRIEND_UID).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      displayName: "Owner Bhai",
      activeLedgerId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      activeLedgerId: LEDGER_ID,
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(friendDb.collection("users").doc(OWNER_UID).get());
  await assertFails(
    friendDb.collection("users").doc(OWNER_UID).update({
      displayName: "Hacked",
      updatedAt: pastTime(1000),
    })
  );
});

test("Owner creates shared ledger, invite lookup works, list invites fails", async () => {
  await seedLedgerWithOwner();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const friendDb = testEnv.authenticatedContext(FRIEND_UID).firestore();

  // Exact invite lookup succeeds for signed-in friend
  await assertSucceeds(friendDb.collection("invites").doc(INVITE_CODE).get());
  // Listing invites is strictly blocked (prevents scraping)
  await assertFails(friendDb.collection("invites").get());
  // Owner filtered query matches Kotlin repository
  await assertSucceeds(
    ownerDb.collection("ledgers").where("memberUids", "array-contains", OWNER_UID).get()
  );
  // Unfiltered ledger list fails
  await assertFails(friendDb.collection("ledgers").get());
});

test("Friend can join ONLY via valid active invite code paired with member doc", async () => {
  await seedLedgerWithOwner();
  const friendDb = testEnv.authenticatedContext(FRIEND_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastTime(2000);

  // Stranger trying to join WITHOUT writing matching member doc fails
  await assertFails(
    strangerDb.collection("ledgers").doc(LEDGER_ID).update({
      memberUids: [OWNER_UID, STRANGER_UID],
      updatedAt: ts,
    })
  );

  // Friend joining with wrong invite code fails
  const badBatch = friendDb.batch();
  badBatch.set(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("members").doc(FRIEND_UID),
    {
      userId: FRIEND_UID,
      displayName: "Rahul",
      role: "member",
      inviteCode: "WRONGC",
      joinedAt: ts,
    }
  );
  badBatch.update(friendDb.collection("ledgers").doc(LEDGER_ID), {
    memberUids: [OWNER_UID, FRIEND_UID],
    updatedAt: ts,
  });
  await assertFails(badBatch.commit());

  // Friend joining atomically with valid invite code succeeds
  const goodBatch = friendDb.batch();
  goodBatch.set(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("members").doc(FRIEND_UID),
    {
      userId: FRIEND_UID,
      displayName: "Rahul",
      role: "member",
      inviteCode: INVITE_CODE,
      joinedAt: ts,
    }
  );
  goodBatch.update(friendDb.collection("ledgers").doc(LEDGER_ID), {
    memberUids: [OWNER_UID, FRIEND_UID],
    updatedAt: ts,
  });
  await assertSucceeds(goodBatch.commit());
});

test("Members can post & toggle slips; author or owner can delete; stranger denied", async () => {
  await seedLedgerWithOwner();
  const friendDb = testEnv.authenticatedContext(FRIEND_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastTime(2000);

  // Join friend first
  const joinBatch = friendDb.batch();
  joinBatch.set(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("members").doc(FRIEND_UID),
    {
      userId: FRIEND_UID,
      displayName: "Rahul",
      role: "member",
      inviteCode: INVITE_CODE,
      joinedAt: ts,
    }
  );
  joinBatch.update(friendDb.collection("ledgers").doc(LEDGER_ID), {
    memberUids: [OWNER_UID, FRIEND_UID],
    updatedAt: ts,
  });
  await assertSucceeds(joinBatch.commit());

  const slipPayload = {
    dateISO: "2026-12-23",
    timeStr: "10:15",
    market: "कल्याण",
    session: "ओपन",
    s1: 500,
    s2: 200,
    s3: 0,
    total: 700,
    map1: { "2": 500 },
    map2: { "14": 200 },
    map3: {},
    rawText: "2.500\n14.200",
    inTotal: true,
    inLoading: true,
    authorId: FRIEND_UID,
    authorName: "Rahul",
    createdAt: ts,
    updatedAt: ts,
  };

  // Friend posts valid slip
  await assertSucceeds(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_1").set(slipPayload)
  );
  // Shadow field attack fails
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_bad").set({
      ...slipPayload,
      isAdmin: true,
    })
  );
  // Future timestamp attack fails
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_future").set({
      ...slipPayload,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Stranger cannot read or post
  await assertFails(
    strangerDb.collection("ledgers").doc(LEDGER_ID).collection("slips").get()
  );
  await assertFails(
    strangerDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_x").set({
      ...slipPayload,
      authorId: STRANGER_UID,
    })
  );

  // Friend can list ONLY their own slips (unfiltered list denied)
  await assertSucceeds(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").where("authorId", "==", FRIEND_UID).get()
  );
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").get()
  );
  // Friend cannot list all members or toggle ON/OFF
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("members").get()
  );
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_1").update({
      inTotal: false,
      updatedAt: pastTime(500),
    })
  );

  // Owner sees friend's slip, members, and can toggle ON/OFF
  await assertSucceeds(
    ownerDb.collection("ledgers").doc(LEDGER_ID).collection("slips").get()
  );
  await assertSucceeds(
    ownerDb.collection("ledgers").doc(LEDGER_ID).collection("members").get()
  );
  await assertSucceeds(
    ownerDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_1").update({
      inTotal: false,
      updatedAt: pastTime(500),
    })
  );
  // Cannot mutate authorId or total
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_1").update({
      total: 99999,
      updatedAt: pastTime(500),
    })
  );

  // Owner posts a slip; friend CANNOT read or delete owner's slip
  await assertSucceeds(
    ownerDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_owner").set({
      ...slipPayload,
      authorId: OWNER_UID,
      authorName: "Owner Bhai",
    })
  );
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_owner").get()
  );
  await assertFails(
    friendDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_owner").delete()
  );

  // Owner CAN delete friend's slip
  await assertSucceeds(
    ownerDb.collection("ledgers").doc(LEDGER_ID).collection("slips").doc("slip_1").delete()
  );
});
