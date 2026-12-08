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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bills").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("parties").doc("p1").set({
      userId: ALICE_UID,
      name: "Aditya",
      partyType: "CUSTOMER",
      balance: 500,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner can create and update BusinessProfile, rejects cross-user and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("business_profile").doc("main").set({
      userId: ALICE_UID,
      businessName: "Hiralal Gandhi Kariyana Store",
      industry: "General Store (Kirana)",
      phone1: "9726975771",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("business_profile").doc("main").update({
      upiId: "hiralal@upi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("business_profile").doc("main").get()
  );

  // Ghost field blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("business_profile").doc("main").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can create and update Bill with PAID, UNPAID, HALF_PAID status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").set({
      userId: ALICE_UID,
      invoiceNumber: 1,
      billType: "SALE",
      partyName: "Cash Sale",
      totalAmount: 715.0,
      receivedAmount: 0.0,
      balanceAmount: 715.0,
      paymentStatus: "UNPAID",
      items: [
        { name: "Moong Dal Peeli", quantity: 2.0, unit: "kilo", pricePerUnit: 200.0, amount: 400.0 },
        { name: "Rahed Daal", quantity: 1.0, unit: "kilo", pricePerUnit: 200.0, amount: 200.0 },
        { name: "Harpic", quantity: 1.0, unit: "pcs", pricePerUnit: 115.0, amount: 115.0 },
      ],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Half payment update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").update({
      receivedAmount: 350.0,
      balanceAmount: 365.0,
      paymentStatus: "HALF_PAID",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Full payment update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").update({
      receivedAmount: 715.0,
      balanceAmount: 0.0,
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid status blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").update({
      paymentStatus: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_2").set({
      userId: ALICE_UID,
      invoiceNumber: 2,
      billType: "SALE",
      partyName: "Aditya",
      totalAmount: 500.0,
      receivedAmount: 500.0,
      balanceAmount: 0.0,
      paymentStatus: "PAID",
      items: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner can manage Parties and Hindi/English/Hinglish Items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("party_1").set({
      userId: ALICE_UID,
      name: "Aditya",
      phone: "9876543210",
      partyType: "CUSTOMER",
      balance: 500.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").set({
      userId: ALICE_UID,
      name: "मूंग दाल पीली",
      code: "MDP01",
      languageTag: "HINDI",
      unit: "kg",
      salePrice: 160.0,
      purchasePrice: 140.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("items").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("items").get());
});
