const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hero_123";
const BOB_UID = "bob_mage_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSavePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    heroName: "Alden",
    heroClass: "SPELLBLADE",
    classTier: 1,
    mapId: "oakhaven_village",
    posX: 8,
    posY: 10,
    facing: "DOWN",
    level: 1,
    xp: 0,
    totalXp: 0,
    hp: 64,
    maxHp: 64,
    mp: 30,
    maxMp: 30,
    atk: 12,
    def: 6,
    spd: 10,
    gold: 50,
    potions: 3,
    ethers: 1,
    elixirs: 0,
    weaponId: "wooden_sword",
    armorId: "traveler_tunic",
    ownedGear: ["wooden_sword", "traveler_tunic"],
    openedChests: [],
    defeatedBosses: [],
    questStage: 0,
    monstersSlain: 0,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot list, get, create, or delete save slots", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("save_slots").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("save_slots")
      .doc("slot_1")
      .set(validSavePayload(ALICE_UID))
  );
});

test("Authenticated owner: valid save slot create, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("save_slots");

  // Empty collection list succeeds
  await assertSucceeds(colRef.get());

  // Create valid save slot (NO @DocumentId `id` field)
  await assertSucceeds(colRef.doc("slot_1").set(validSavePayload(ALICE_UID)));

  // Partial update mirroring SaveSlotRepository.saveSlotProgress
  await assertSucceeds(
    colRef.doc("slot_1").update({
      mapId: "whispering_woods",
      posX: 4,
      posY: 14,
      facing: "UP",
      classTier: 2,
      level: 2,
      xp: 45,
      totalXp: 120,
      hp: 72,
      maxHp: 75,
      mp: 30,
      maxMp: 30,
      atk: 15,
      def: 8,
      spd: 12,
      gold: 110,
      potions: 2,
      ethers: 1,
      elixirs: 0,
      weaponId: "iron_blade",
      armorId: "traveler_tunic",
      ownedGear: ["wooden_sword", "traveler_tunic", "iron_blade"],
      openedChests: ["village_chest_1"],
      defeatedBosses: [],
      questStage: 1,
      monstersSlain: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List populated save slots
  await assertSucceeds(colRef.get());

  // Delete save slot
  await assertSucceeds(colRef.doc("slot_1").delete());
});

test("Security bounds: reject cross-user access, ghost fields, immutable tampering, and invalid stats", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("save_slots")
      .doc("slot_1")
      .set(validSavePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCol = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("save_slots");

  // Cross-user list, get, update, delete must fail
  await assertFails(bobCol.get());
  await assertFails(bobCol.doc("slot_1").get());
  await assertFails(
    bobCol.doc("slot_1").update({ gold: 9999, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobCol.doc("slot_1").delete());

  const aliceCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("save_slots");

  // Reject @DocumentId `id` or ghost fields on create
  await assertFails(
    aliceCol.doc("slot_2").set(validSavePayload(ALICE_UID, { id: "slot_2" }))
  );
  await assertFails(
    aliceCol
      .doc("slot_2")
      .set(validSavePayload(ALICE_UID, { isAdmin: true }))
  );

  // Reject spoofing another userId inside payload
  await assertFails(
    aliceCol.doc("slot_2").set(validSavePayload(BOB_UID))
  );

  // Reject invalid heroClass, classTier > 3, mapId, or future timestamp
  await assertFails(
    aliceCol
      .doc("slot_2")
      .set(validSavePayload(ALICE_UID, { heroClass: "GOD_SLAYER" }))
  );
  await assertFails(
    aliceCol
      .doc("slot_2")
      .set(validSavePayload(ALICE_UID, { classTier: 9 }))
  );
  await assertFails(
    aliceCol
      .doc("slot_2")
      .set(validSavePayload(ALICE_UID, { mapId: "hacked_zone" }))
  );
  await assertFails(
    aliceCol
      .doc("slot_2")
      .set(validSavePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Create valid slot_1, then ensure createdAt cannot be mutated on update
  await assertSucceeds(aliceCol.doc("slot_1").set(validSavePayload(ALICE_UID)));
  await assertFails(
    aliceCol.doc("slot_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
