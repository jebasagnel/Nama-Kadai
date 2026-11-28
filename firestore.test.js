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

function validProfile(uid, now) {
  return {
    userId: uid,
    ownerName: "Karthik",
    restaurantName: "Mylapore Tiffin",
    mobileNumber: "9840012345",
    language: "ENGLISH",
    businessDayEndMinutes: 60,
    pendingBusinessDayEndMinutes: 60,
    pendingBusinessDayEffectiveDate: "",
    setupCompleted: true,
    settingsPinHash: "",
    upiQrBase64: "",
    createdAt: now,
    updatedAt: now,
  };
}

function validOrder(now) {
  return {
    requestId: "req_order_1",
    orderType: "DINE_IN",
    status: "ORDERED",
    tableId: "table_1",
    tableName: "Table 1",
    peopleCount: 2,
    takeawayCode: "",
    takeawayNumber: 0,
    customerName: "Ravi",
    businessDate: "2026-11-28",
    lines: [
      {
        itemId: "item_1",
        itemName: "Filter Coffee",
        categoryId: "cat_1",
        categoryName: "Beverages",
        unitPricePaise: 3000,
        quantity: 2,
      },
    ],
    totalPaise: 6000,
    paymentMethod: "",
    amountReceivedPaise: 0,
    paymentRequestId: "",
    collected: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any restaurant collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("Authenticated owner profile CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      restaurantName: "Adyar Coffee",
      upiId: "adyar@okaxis",
      biometricEnabled: true,
      appLockEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      restaurantName: "Bad Time",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ restaurantName: "Hacked", updatedAt: now }));
});

test("Categories, Items, and Tables enforce bounds and reject @DocumentId id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_1").set({
      name: "Veg curry",
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_2").set({
      id: "cat_2",
      name: "Extra id",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").set({
      categoryId: "cat_1",
      name: "Filter Coffee",
      pricePaise: 3000,
      active: true,
      archived: false,
      photoBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tables").doc("table_1").set({
      name: "Table 1",
      totalSeats: 4,
      occupiedSeats: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Occupied seats cannot exceed totalSeats
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tables").doc("table_1").update({
      occupiedSeats: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Orders enforce Ordered -> Completed/Cancelled terminal lock and allowlisted mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").set(validOrder(now))
  );

  // Add item while ORDERED
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      lines: [
        {
          itemId: "item_1",
          itemName: "Filter Coffee",
          categoryId: "cat_1",
          categoryName: "Beverages",
          unitPricePaise: 3000,
          quantity: 3,
        },
      ],
      totalPaise: 9000,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Complete payment
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "COMPLETED",
      paymentMethod: "CASH",
      amountReceivedPaise: 10000,
      paymentRequestId: "pay_1",
      collected: true,
      paidAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot modify or cancel once COMPLETED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      totalPaise: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
